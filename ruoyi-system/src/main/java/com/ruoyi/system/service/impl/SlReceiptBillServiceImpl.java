package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

import cn.hutool.core.util.IdUtil;
import cn.hutool.json.JSONUtil;
import com.github.pagehelper.PageHelper;
import com.google.common.collect.Sets;
import com.ruoyi.common.constant.BusinessConstants;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BillStatus;
import com.ruoyi.common.enums.BillType;
import com.ruoyi.common.exception.base.BaseException;
import com.ruoyi.common.query.PageQuery;
import com.ruoyi.common.utils.*;
import com.ruoyi.common.utils.bean.BeanUtils;
import com.ruoyi.common.utils.stream.StreamUtils;
import com.ruoyi.system.domain.SlCustomer;
import com.ruoyi.system.domain.SlReceiptSubmissionRecord;
import com.ruoyi.system.domain.SlRegion;
import com.ruoyi.system.domain.page.BillPageQuery;
import com.ruoyi.system.domain.query.BillQueryParam;
import com.ruoyi.system.domain.query.BillRecordQueryParam;
import com.ruoyi.system.domain.query.CustomerQueryParam;
import com.ruoyi.system.domain.query.UserQueryParam;
import com.ruoyi.system.domain.query.req.BillRecordQuery;
import com.ruoyi.system.domain.query.req.BillSettledReq;
import com.ruoyi.system.domain.query.req.IdsReq;
import com.ruoyi.system.domain.vo.BillGroupVo;
import com.ruoyi.system.domain.vo.SlReceiptBillStatisticsVo;
import com.ruoyi.system.domain.vo.SlReceiptBillVo;
import com.ruoyi.system.domain.vo.TicketReminderDashboardVo;
import com.ruoyi.system.domain.vo.TicketReminderItemVo;
import com.ruoyi.system.mapper.*;
import com.ruoyi.system.service.ISlCustomerService;
import com.ruoyi.system.service.ISysUserService;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.compress.utils.Lists;
import org.apache.poi.ss.formula.functions.T;
import org.apache.poi.util.StringUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.domain.SlReceiptBill;
import com.ruoyi.system.service.ISlReceiptBillService;
import org.springframework.transaction.annotation.Transactional;

import javax.validation.constraints.Size;

/**
 * 收据单Service业务层处理
 * 
 * @author axiang
 * @date 2026-01-11
 */
@Service
public class SlReceiptBillServiceImpl implements ISlReceiptBillService 
{
    @Autowired
    private SlReceiptBillMapper slReceiptBillMapper;
    @Autowired
    private ISysUserService iSysUserService;
    @Autowired
    private ISlCustomerService iSlCustomerService;
    @Autowired
    private SlRegionMapper slRegionMapper;
    @Autowired
    private SlReceiptSubmissionRecordMapper slReceiptSubmissionRecordMapper;
    @Autowired
    private SlCustomerMapper slCustomerMapper;
    @Autowired
    private SysUserMapper sysUserMapper;

    /**
     * 查询收据单
     * 
     * @param id 收据单主键
     * @return 收据单
     */
    @Override
    public SlReceiptBill selectSlReceiptBillById(Long id)
    {
        return slReceiptBillMapper.selectSlReceiptBillById(id);
    }

    @Override
    public List<SlReceiptBill> selectSlReceiptBillList(SlReceiptBill slReceiptBill) {
        return slReceiptBillMapper.selectSlReceiptBillList(slReceiptBill);
    }

    /**
     * 查询收据单列表
     *
     * @return 收据单
     */
    @Override
    public TableDataInfo<SlReceiptBillVo> pageList(BillPageQuery query)
    {
        BillQueryParam params = buildBillQueryParams(query);
        Long count = slReceiptBillMapper.countParams(params);
        List<SlReceiptBill> slReceiptBills= slReceiptBillMapper.listParams(params, query);
        List<SlReceiptBillVo> slReceiptBillVos = translateVo(slReceiptBills);
        return new TableDataInfo<SlReceiptBillVo>(slReceiptBillVos, count);
    }

    @Override
    public SlReceiptBillStatisticsVo statisticsAmountAndCount(BillPageQuery query) {
        query.setStatusSet(BillStatus.valid());
        return slReceiptBillMapper.statisticsAmountAndCount(buildBillQueryParams(query));
    }

    @Override
    public TicketReminderDashboardVo ticketReminders() {
        TicketReminderDashboardVo vo = new TicketReminderDashboardVo();

        BillRecordQueryParam submittedRecordParam = new BillRecordQueryParam();
        submittedRecordParam.setStatusSet(Sets.newHashSet(BillStatus.SETTLING.getCode()));
        List<SlReceiptSubmissionRecord> submittedRecords = slReceiptSubmissionRecordMapper.listParams(submittedRecordParam, null);
        vo.setSubmittedUnpaidList(buildSubmittedUnpaidReminders(submittedRecords));

        BillQueryParam needSubmitParam = new BillQueryParam();
        needSubmitParam.setStatusSet(Sets.newHashSet(BillStatus.UNSETTLED.getCode()));
        needSubmitParam.setEndTime(LocalDate.now().withDayOfMonth(1));
        List<SlReceiptBill> needSubmitBills = slReceiptBillMapper.listParams(needSubmitParam, null);
        vo.setNeedSubmitList(buildNeedSubmitReminders(needSubmitBills));

        return vo;
    }

    @Override
    @Transactional(rollbackFor = {Exception.class, RuntimeException.class})
    public AjaxResult batchDeliver(IdsReq req) {
        //生成交票记录 更改票据状态
        List<SlReceiptBill> slReceiptBills = slReceiptBillMapper.selectBatchByIds(req.getIds());
        if(CollectionUtils.isEmpty(slReceiptBills)){
            return AjaxResult.success();
        }
        Integer ticketTotalCount = slReceiptBills.stream().map(SlReceiptBill::getTicketCount).reduce(0, Integer::sum);
        int size = slReceiptBills.stream().filter(slReceiptBill -> slReceiptBill.getStatus() != BillStatus.UNSETTLED.getCode()).collect(Collectors.toList()).size();
        if (size > 0){
            return AjaxResult.error("选择的票据存在已经结算，请重新选择");
        }
        Set<Long> idsSets = StreamUtils.toSet(slReceiptBills, SlReceiptBill::getId);
        String idsJsonStr = JSONUtil.toJsonStr(idsSets);
        SlReceiptSubmissionRecord record = new SlReceiptSubmissionRecord();
        record.setId(IdUtil.getSnowflake().nextId());
        record.setRecordDate(DateUtils.getNowDate());
        Long operatorId = SecurityUtils.getUserId();
        record.setOperatorId(operatorId);
        record.setReceiptIds(idsJsonStr);
        record.setReceiptCount(ticketTotalCount);
        record.setStatus(BillStatus.SETTLING.getCode());
        record.setRemark("批量交票");
        record.setCreateTime(DateUtils.getNowDate());
        record.setTotalAmount(slReceiptBills.stream().map(SlReceiptBill::getAmount).reduce(BigDecimal::add).orElse(BigDecimal.ZERO));
        slReceiptBills.forEach(slReceiptBill -> {
            slReceiptBill.setStatus(BillStatus.SETTLING.getCode());
            slReceiptBill.setUpdateTime(DateUtils.getNowDate());
            slReceiptBill.setUpdateBy(operatorId.toString());
            slReceiptBill.setOutTicketTime(LocalDate.now());
        });
        slReceiptSubmissionRecordMapper.insertSlReceiptSubmissionRecord(record);

        slReceiptBillMapper.updateBatch(slReceiptBills);
        return AjaxResult.success();
    }

    @Override
    public TableDataInfo deliverList(BillRecordQuery query) {
        BillRecordQueryParam queryParam = buildBillRecordQueryParam(query);
        Long count = slReceiptSubmissionRecordMapper.countParams(queryParam);
        if (count <= 0){
            return new TableDataInfo();
        }
        List<SlReceiptSubmissionRecord> slReceiptSubmissionRecords = slReceiptSubmissionRecordMapper.listParams(queryParam,query);
        Set<Long> list = StreamUtils.toSet(slReceiptSubmissionRecords, SlReceiptSubmissionRecord::getOperatorId);
        UserQueryParam userQueryParam = new UserQueryParam();
        userQueryParam.setUserIds(list);
        List<SysUser> sysUsers = iSysUserService.listParams(userQueryParam,null);
        Map<Long, String> nameMap = StreamUtils.toMap2(sysUsers, SysUser::getUserId, SysUser::getNickName);
        Map<Long, String> billIdsMap = StreamUtils.toMap2(slReceiptSubmissionRecords, SlReceiptSubmissionRecord::getId, SlReceiptSubmissionRecord::getReceiptIds);
        Set<Long> billIds = Sets.newHashSet();
        billIdsMap.entrySet().forEach(entry -> {
            List<Long> billItemIds = JSONUtil.toList(entry.getValue(), Long.class);
            billIds.addAll(billItemIds);
        });

        List<SlReceiptBill> slReceiptBills = slReceiptBillMapper.selectBatchByIds(new ArrayList<>(billIds));
        Map<Long, SlReceiptBill> billMap = StreamUtils.toMap(slReceiptBills, SlReceiptBill::getId);
        Set<Long> customerIds = StreamUtils.toSet(slReceiptBills, SlReceiptBill::getCustomerId);
        List<SlCustomer> slCustomers = slCustomerMapper.selectByIds(customerIds);
        Map<Long, String> customerNameMap = StreamUtils.toMap2(slCustomers, SlCustomer::getId, SlCustomer::getName);
        Map<Long, String> billNameMap = StreamUtils.toMap2(slReceiptBills, SlReceiptBill::getId, slReceiptBill -> customerNameMap.get(slReceiptBill.getCustomerId()));

        slReceiptSubmissionRecords.forEach(slReceiptSubmissionRecord -> {
            slReceiptSubmissionRecord.setOperatorName(nameMap.get(slReceiptSubmissionRecord.getOperatorId()));
            slReceiptSubmissionRecord.setStatusName(BillStatus.getByCode(slReceiptSubmissionRecord.getStatus()).getDesc());
            String receiptIds = slReceiptSubmissionRecord.getReceiptIds();
            List<Long> billItemIds = JSONUtil.toList(receiptIds, Long.class);
            List<SlReceiptBill> bills = StreamUtils.toList(billItemIds, billMap::get);
            List<SlReceiptBill> settledBills = StreamUtils.filter(bills, bill -> bill.getStatus() == BillStatus.SETTLED.getCode());
            BigDecimal settledAmount = settledBills.stream().map(SlReceiptBill::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            Integer settledCount = settledBills.stream().map(SlReceiptBill::getTicketCount).reduce(0, Integer::sum);
            Integer totalCount = bills.stream().map(SlReceiptBill::getTicketCount).reduce(0, Integer::sum);
            //根据billids获取customer名称
            String nameCollect = billItemIds.stream()
                    .map(billNameMap::get)
                    .distinct()  // 去除重复的名称
                    .collect(Collectors.joining(","));
            slReceiptSubmissionRecord.setDesc(nameCollect);
            slReceiptSubmissionRecord.setSettledAmount(settledAmount);
            slReceiptSubmissionRecord.setSettledCount(settledCount);
            slReceiptSubmissionRecord.setReceiptCount(totalCount);

            int status = settledBills.size() == bills.size() ? BillStatus.SETTLED.getCode() : BillStatus.SETTLING.getCode();
            slReceiptSubmissionRecord.setStatus(status);
            slReceiptSubmissionRecord.setStatusName(BillStatus.getByCode(status).getDesc());
        });
        //数据量少直接在查询出
        return new TableDataInfo(slReceiptSubmissionRecords,count);
    }

    private BillRecordQueryParam buildBillRecordQueryParam(BillRecordQuery query) {
        BillRecordQueryParam billRecordQueryParam = new BillRecordQueryParam();
        BeanUtils.copyProperties(query, billRecordQueryParam);
        if(StringUtils.isNotBlank(query.getNickName())){
            List<SysUser> sysUsers = sysUserMapper.likeByName(query.getNickName());
            billRecordQueryParam.setUserIds(StreamUtils.toSet(sysUsers, SysUser::getUserId));
        }
        if (query.getStatus()!=null){
            billRecordQueryParam.setStatusSet(Sets.newHashSet(query.getStatus()));
        }
        return billRecordQueryParam;
    }

    @Override
    public List<BillGroupVo> deliverGroup(Long recordId) {
        SlReceiptSubmissionRecord record = slReceiptSubmissionRecordMapper.selectSlReceiptSubmissionRecordById(recordId);
        if (record==null){
            return new ArrayList<>();
        }
        String receiptIds = record.getReceiptIds();
        // 使用 List 作为中间转换
        List<Long> idList = JSONUtil.toList(receiptIds, Long.class);
        List<SlReceiptBill> slReceiptBills = slReceiptBillMapper.selectBatchByIds(idList);
        if (CollectionUtils.isEmpty(slReceiptBills)){
            return new ArrayList<>();
        }
        Map<Long, List<SlReceiptBill>> groupBillMap = StreamUtils.groupToMap(slReceiptBills, SlReceiptBill::getCustomerId);
        Set<Long> customerIds = groupBillMap.keySet();
        List<SlCustomer> customers =slCustomerMapper.selectByIds(customerIds);
        Map<Long, String> customerNameMap = StreamUtils.toMap2(customers, SlCustomer::getId, SlCustomer::getName);
        return StreamUtils.toList(customerIds, customerId -> {
            BillGroupVo vo = new BillGroupVo();
            vo.setCustomerId(customerId.toString());
            vo.setCustomerName(customerNameMap.get(customerId));
            List<SlReceiptBill> receiptBills = groupBillMap.get(customerId);
            //将receiptBills按照时间正序排序
            receiptBills.sort(Comparator.comparing(SlReceiptBill::getDate));
            List<SlReceiptBill> settledBills = StreamUtils.filter(receiptBills, receiptBill -> receiptBill.getStatus().equals(BillStatus.SETTLED.getCode()));
            List<BigDecimal> settledAmounts = StreamUtils.toList(settledBills, SlReceiptBill::getAmount);
            BigDecimal settledAmount = BigDecimal.ZERO;
            if(CollectionUtils.isNotEmpty(settledAmounts)){
                settledAmount= settledAmounts.stream().reduce(BigDecimal::add).orElse(BigDecimal.ZERO);
            }
            Integer count = receiptBills.stream().map(SlReceiptBill::getTicketCount).reduce(0, Integer::sum);
            vo.setSettledAmount(settledAmount);
            vo.setReceiptBillVos(translateVo(receiptBills));
            vo.setTicketCount(count);
            vo.setTotalAmount(receiptBills.stream().map(SlReceiptBill::getAmount).reduce(BigDecimal::add).orElse(BigDecimal.ZERO));
            vo.setStartTime(receiptBills.get(0).getDate());
            vo.setEndTime(receiptBills.get(receiptBills.size() - 1).getDate());
            return vo;
        });
    }

    @Override
    @Transactional(rollbackFor = {Exception.class, RuntimeException.class})
    public void batchSettle(BillSettledReq req) {
        if (CollectionUtils.isEmpty(req.getIds())){
            return;
        }
        SlReceiptSubmissionRecord record = slReceiptSubmissionRecordMapper.selectById(req.getRecordId());
        List<Long> list = JSONUtil.toList(record.getReceiptIds(), Long.class);
        List<Long> billIds = req.getIds();
        //判断billIds是否全部在list中存在
        if (!list.containsAll(billIds)){
            throw new BaseException("参数错误");
        }
        //查询交票记录
        slReceiptBillMapper.updateStatus(Sets.newHashSet(req.getIds()), BillStatus.SETTLED.getCode());

        if(CollectionUtils.isNotEmpty(list)){
            List<SlReceiptBill> slReceiptBills = slReceiptBillMapper.selectBatchByIds(list);
            List<SlReceiptBill> notSettledBills = StreamUtils.filter(slReceiptBills, bill -> !bill.getStatus().equals(BillStatus.SETTLED.getCode()));
            if(CollectionUtils.isEmpty(notSettledBills)){
                record.setStatus(BillStatus.SETTLED.getCode());
                slReceiptSubmissionRecordMapper.updateSlReceiptSubmissionRecord(record);
            }
        }

    }

    private BillQueryParam buildBillQueryParams(BillPageQuery query) {
        BillQueryParam param = new BillQueryParam();
        if (query.getStartTime()!=null){
            param.setStartTime(query.getStartTime());
        }
        if (query.getEndTime()!=null){
            param.setEndTime(query.getEndTime());
        }
        if (query.getReceiptType()!=null){
            param.setReceiptType(query.getReceiptType());
        }
        if (query.getStatusSet()!=null){
            param.setStatusSet(Sets.newHashSet(query.getStatusSet()));
        }
        if (query.getCustomerId()!=null){
            param.setCustomerIds(Sets.newHashSet(query.getCustomerId()));
        }
        if (query.getInvoiceUserId()!=null){
            param.setInvoiceUserIds(Sets.newHashSet(query.getInvoiceUserId()));
        }
        if (StringUtils.isNotBlank(query.getCustomerName())){
            List<SlCustomer> slCustomers = slCustomerMapper.likeByName(query.getCustomerName());
            param.setCustomerIds(StreamUtils.toSet(slCustomers, SlCustomer::getId));
        }
        if (StringUtils.isNotBlank(query.getRegionCode())){
            param.setRegionCode(query.getRegionCode());
        }
        return param;
    }

    private List<TicketReminderItemVo> buildSubmittedUnpaidReminders(List<SlReceiptSubmissionRecord> records) {
        if (CollectionUtils.isEmpty(records)) {
            return new ArrayList<>();
        }
        Set<Long> billIds = new HashSet<>();
        Map<Long, List<Long>> recordBillIdsMap = new LinkedHashMap<>();
        records.forEach(record -> {
            List<Long> recordBillIds = parseReceiptIds(record.getReceiptIds());
            if (CollectionUtils.isNotEmpty(recordBillIds)) {
                recordBillIdsMap.put(record.getId(), recordBillIds);
                billIds.addAll(recordBillIds);
            }
        });
        if (CollectionUtils.isEmpty(billIds)) {
            return new ArrayList<>();
        }
        List<SlReceiptBill> allBills = slReceiptBillMapper.selectBatchByIds(new ArrayList<>(billIds));
        if (CollectionUtils.isEmpty(allBills)) {
            return new ArrayList<>();
        }
        Map<Long, SlReceiptBill> billMap = StreamUtils.toMap(allBills, SlReceiptBill::getId);
        Map<Long, SlReceiptSubmissionRecord> recordMap = StreamUtils.toMap(records, SlReceiptSubmissionRecord::getId);
        List<SlReceiptBill> submittedBills = allBills.stream()
                .filter(bill -> Objects.equals(bill.getStatus(), BillStatus.SETTLING.getCode()))
                .collect(Collectors.toList());
        Map<Long, String> customerNameMap = getCustomerNameMap(submittedBills);
        LocalDate today = LocalDate.now();
        List<TicketReminderItemVo> reminderItems = new ArrayList<>();

        recordBillIdsMap.forEach((recordId, recordBillIds) -> {
            SlReceiptSubmissionRecord record = recordMap.get(recordId);
            if (record == null) {
                return;
            }
            List<SlReceiptBill> recordBills = recordBillIds.stream()
                    .map(billMap::get)
                    .filter(Objects::nonNull)
                    .filter(bill -> Objects.equals(bill.getStatus(), BillStatus.SETTLING.getCode()))
                    .collect(Collectors.toList());
            if (CollectionUtils.isEmpty(recordBills)) {
                return;
            }
            Map<Long, List<SlReceiptBill>> groupMap = recordBills.stream()
                    .filter(bill -> bill.getCustomerId() != null)
                    .collect(Collectors.groupingBy(SlReceiptBill::getCustomerId));
            groupMap.forEach((customerId, groupBills) -> {
                LocalDate outTicketTime = record.getRecordDate() == null
                        ? groupBills.get(0).getOutTicketTime()
                        : toLocalDate(record.getRecordDate());
                TicketReminderItemVo item = new TicketReminderItemVo();
                item.setRecordId(recordId == null ? "" : recordId.toString());
                item.setCustomerId(customerId == null ? "" : customerId.toString());
                item.setCustomerName(customerNameMap.get(customerId));
                item.setOutTicketTime(formatLocalDate(outTicketTime));
                item.setOutTicketDays(outTicketTime == null ? 0 : (int) ChronoUnit.DAYS.between(outTicketTime, today));
                item.setBillCount(groupBills.size());
                item.setTicketCount(sumTicketCount(groupBills));
                item.setAmount(sumAmount(groupBills));
                reminderItems.add(item);
            });
        });

        return reminderItems.stream()
                .sorted((left, right) -> {
                    int daysCompare = right.getOutTicketDays().compareTo(left.getOutTicketDays());
                    if (daysCompare != 0) {
                        return daysCompare;
                    }
                    return right.getAmount().compareTo(left.getAmount());
                })
                .collect(Collectors.toList());
    }

    private List<Long> parseReceiptIds(String receiptIds) {
        if (StringUtils.isBlank(receiptIds)) {
            return new ArrayList<>();
        }
        try {
            return JSONUtil.toList(receiptIds, Long.class);
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private List<TicketReminderItemVo> buildNeedSubmitReminders(List<SlReceiptBill> bills) {
        if (CollectionUtils.isEmpty(bills)) {
            return new ArrayList<>();
        }
        Map<Long, String> customerNameMap = getCustomerNameMap(bills);
        DateTimeFormatter monthFormatter = DateTimeFormatter.ofPattern("yyyy-MM");
        LocalDate today = LocalDate.now();
        Map<String, List<SlReceiptBill>> groupMap = bills.stream()
                .filter(bill -> bill.getDate() != null)
                .collect(Collectors.groupingBy(bill -> {
                    LocalDate billDate = toLocalDate(bill.getDate());
                    return bill.getCustomerId() + "|" + monthFormatter.format(billDate);
                }));

        return groupMap.values().stream().map(groupBills -> {
            SlReceiptBill first = groupBills.get(0);
            LocalDate billDate = groupBills.stream()
                    .map(SlReceiptBill::getDate)
                    .map(this::toLocalDate)
                    .min(LocalDate::compareTo)
                    .orElse(toLocalDate(first.getDate()));
            TicketReminderItemVo item = new TicketReminderItemVo();
            item.setCustomerId(first.getCustomerId() == null ? "" : first.getCustomerId().toString());
            item.setCustomerName(customerNameMap.get(first.getCustomerId()));
            item.setMonth(monthFormatter.format(billDate));
            item.setOutTicketTime(formatLocalDate(billDate));
            item.setOutTicketDays((int) ChronoUnit.DAYS.between(billDate, today));
            item.setBillCount(groupBills.size());
            item.setTicketCount(sumTicketCount(groupBills));
            item.setAmount(sumAmount(groupBills));
            return item;
        })
                .sorted((left, right) -> {
                    int daysCompare = right.getOutTicketDays().compareTo(left.getOutTicketDays());
                    if (daysCompare != 0) {
                        return daysCompare;
                    }
                    int amountCompare = right.getAmount().compareTo(left.getAmount());
                    if (amountCompare != 0) {
                        return amountCompare;
                    }
                    return left.getMonth().compareTo(right.getMonth());
                })
                .collect(Collectors.toList());
    }

    private Map<Long, String> getCustomerNameMap(List<SlReceiptBill> bills) {
        Set<Long> customerIds = StreamUtils.toSet(bills, SlReceiptBill::getCustomerId);
        if (CollectionUtils.isEmpty(customerIds)) {
            return new HashMap<>();
        }
        List<SlCustomer> customers = slCustomerMapper.selectByIds(customerIds);
        return StreamUtils.toMap2(customers, SlCustomer::getId, SlCustomer::getName);
    }

    private BigDecimal sumAmount(List<SlReceiptBill> bills) {
        return bills.stream()
                .map(SlReceiptBill::getAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private Integer sumTicketCount(List<SlReceiptBill> bills) {
        return bills.stream()
                .map(SlReceiptBill::getTicketCount)
                .filter(Objects::nonNull)
                .reduce(0, Integer::sum);
    }

    private String formatLocalDate(LocalDate value) {
        return value == null ? "" : value.toString();
    }

    private LocalDate toLocalDate(Date value) {
        return value.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private List<SlReceiptBillVo> translateVo(List<SlReceiptBill> slReceiptBills) {
        if (CollectionUtils.isEmpty(slReceiptBills)){
            return Lists.newArrayList();
        }
        Set<String> regionCodes = StreamUtils.toSet(slReceiptBills, SlReceiptBill::getRegionCode);
        List<SlRegion> slRegions = slRegionMapper.selectByCodes(regionCodes);
        Map<String, String> regionMap = StreamUtils.toMap(slRegions, SlRegion::getCode, SlRegion::getName);
        Set<Long> invoiceUserIds = StreamUtils.toSet(slReceiptBills, SlReceiptBill::getInvoiceUserId);
        Set<Long> customerIds = StreamUtils.toSet(slReceiptBills, SlReceiptBill::getCustomerId);
        UserQueryParam userQueryParam = new UserQueryParam();
        CustomerQueryParam customerQueryParam = new CustomerQueryParam();
        userQueryParam.setUserIds(invoiceUserIds);
        List<SysUser> invoiceUsers = iSysUserService.listParams(userQueryParam,null);
        customerQueryParam.setUserIds(customerIds);
        List<SlCustomer> customers = iSlCustomerService.listParams(customerQueryParam,null);
        Map<Long,String> userMap = StreamUtils.toMap(invoiceUsers, SysUser::getUserId, SysUser::getNickName);
        Map<Long,String> customerMap = StreamUtils.toMap(customers, SlCustomer::getId, SlCustomer::getName);
        return slReceiptBills.stream().map(slReceiptBill -> {
            SlReceiptBillVo slReceiptBillVo = new SlReceiptBillVo();
            BeanUtils.copyProperties(slReceiptBill,slReceiptBillVo);
            slReceiptBillVo.setReceiptId(slReceiptBill.getId().toString());
            slReceiptBillVo.setInvoiceUserName(userMap.get(slReceiptBill.getInvoiceUserId()));
            slReceiptBillVo.setCustomerName(customerMap.get(slReceiptBill.getCustomerId()));
            slReceiptBillVo.setStatusName(BillStatus.getDescByCode(slReceiptBill.getStatus()));
            slReceiptBillVo.setReceiptTypeName(BillType.getDescByCode(slReceiptBill.getReceiptType()));
            slReceiptBillVo.setRegionName(regionMap.get(slReceiptBill.getRegionCode()));
            return slReceiptBillVo;
        }).collect(Collectors.toList());

    }

    /**
     * 新增收据单
     * 
     * @param slReceiptBill 收据单
     * @return 结果
     */
    @Override
    public int insertSlReceiptBill(SlReceiptBill slReceiptBill)
    {
        //新增并发插入锁
        slReceiptBill.setId(IdUtil.getSnowflake().nextId());
        slReceiptBill.setReceiptNo(BusinessConstants.SL_TICKET_NO_PREFIX+IdUtil.fastSimpleUUID());
        slReceiptBill.setCreateTime(DateUtils.getNowDate());
        return slReceiptBillMapper.insertSlReceiptBill(slReceiptBill);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int insertSlReceiptBills(List<SlReceiptBill> slReceiptBills)
    {
        if (CollectionUtils.isEmpty(slReceiptBills)) {
            return 0;
        }
        int rows = 0;
        for (SlReceiptBill slReceiptBill : slReceiptBills) {
            rows += insertSlReceiptBill(slReceiptBill);
        }
        return rows;
    }

    /**
     * 修改收据单
     * 
     * @param slReceiptBill 收据单
     * @return 结果
     */
    @Override
    public int updateSlReceiptBill(SlReceiptBill slReceiptBill)
    {
        Integer status = slReceiptBill.getStatus();
        if ((Objects.equals(status, BillStatus.SETTLING.getCode()) || Objects.equals(status, BillStatus.SETTLED.getCode()))
                && slReceiptBill.getOutTicketTime() == null) {
            slReceiptBill.setOutTicketTime(LocalDate.now());
        }
        slReceiptBill.setUpdateTime(DateUtils.getNowDate());
        return slReceiptBillMapper.updateSlReceiptBill(slReceiptBill);
    }

    /**
     * 批量删除收据单
     * 
     * @param ids 需要删除的收据单主键
     * @return 结果
     */
    @Override
    public int deleteSlReceiptBillByIds(Long[] ids)
    {
        return slReceiptBillMapper.deleteSlReceiptBillByIds(ids);
    }

    /**
     * 删除收据单信息
     * 
     * @param id 收据单主键
     * @return 结果
     */
    @Override
    public int deleteSlReceiptBillById(Long id)
    {
        return slReceiptBillMapper.deleteSlReceiptBillById(id);
    }


}
