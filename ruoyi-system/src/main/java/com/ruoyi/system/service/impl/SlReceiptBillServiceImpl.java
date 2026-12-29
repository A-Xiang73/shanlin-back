package com.ruoyi.system.service.impl;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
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
import com.ruoyi.system.domain.vo.DeliverMerchantSummaryVo;
import com.ruoyi.system.domain.vo.MerchantMonthlyTicketOverviewVo;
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
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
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
        if (req == null || CollectionUtils.isEmpty(req.getIds())) {
            return AjaxResult.error("请选择要交票的票据");
        }
        //生成交票记录 更改票据状态
        List<SlReceiptBill> slReceiptBills = slReceiptBillMapper.selectBatchByIds(req.getIds());
        if(CollectionUtils.isEmpty(slReceiptBills)){
            return AjaxResult.error("未找到对应的票据记录");
        }
        Integer ticketTotalCount = slReceiptBills.stream()
                .map(SlReceiptBill::getTicketCount)
                .filter(Objects::nonNull)
                .reduce(0, Integer::sum);
        long invalidCount = slReceiptBills.stream()
                .filter(slReceiptBill -> !Objects.equals(slReceiptBill.getStatus(), BillStatus.UNSETTLED.getCode()))
                .count();
        if (invalidCount > 0){
            return AjaxResult.error("选择的票据存在已交票或已结算的记录，请重新选择");
        }
        Set<Long> idsSets = StreamUtils.toSet(slReceiptBills, SlReceiptBill::getId);
        String idsJsonStr = JSONUtil.toJsonStr(idsSets);
        SlReceiptSubmissionRecord record = new SlReceiptSubmissionRecord();
        record.setId(IdUtil.getSnowflake().nextId());
        LocalDate deliverDate = req.getOutTicketTime() != null ? req.getOutTicketTime() : LocalDate.now();
        record.setRecordDate(Date.from(deliverDate.atStartOfDay(ZoneId.systemDefault()).toInstant()));
        Long operatorId = SecurityUtils.getUserId();
        record.setOperatorId(operatorId);
        record.setReceiptIds(idsJsonStr);
        record.setReceiptCount(ticketTotalCount);
        record.setStatus(BillStatus.SETTLING.getCode());
        String customRemark = StringUtils.isNotBlank(req.getRemark()) ? req.getRemark().trim() : null;
        record.setRemark(customRemark != null ? customRemark : (slReceiptBills.size() == 1 ? "单笔交票" : "批量交票"));
        record.setCreateTime(DateUtils.getNowDate());
        BigDecimal totalAmount = slReceiptBills.stream()
                .map(SlReceiptBill::getAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        record.setTotalAmount(totalAmount);
        slReceiptBills.forEach(slReceiptBill -> {
            slReceiptBill.setStatus(BillStatus.SETTLING.getCode());
            slReceiptBill.setUpdateTime(DateUtils.getNowDate());
            slReceiptBill.setUpdateBy(operatorId.toString());
            slReceiptBill.setOutTicketTime(deliverDate);
        });
        slReceiptSubmissionRecordMapper.insertSlReceiptSubmissionRecord(record);

        slReceiptBillMapper.updateBatch(slReceiptBills);
        Map<String, Object> result = new HashMap<>();
        result.put("recordId", record.getId() == null ? "" : record.getId().toString());
        result.put("billCount", slReceiptBills.size());
        result.put("ticketCount", ticketTotalCount);
        result.put("totalAmount", scale2(totalAmount));
        return AjaxResult.success("交票成功", result);
    }

    @Override
    @Transactional(rollbackFor = {Exception.class, RuntimeException.class})
    public AjaxResult cancelDeliver(IdsReq req) {
        if (req == null || CollectionUtils.isEmpty(req.getIds())) {
            return AjaxResult.error("请选择需要取消交票的票据");
        }
        List<SlReceiptBill> bills = slReceiptBillMapper.selectBatchByIds(req.getIds());
        if (CollectionUtils.isEmpty(bills)) {
            return AjaxResult.error("未找到对应的票据记录");
        }
        boolean hasSettled = bills.stream().anyMatch(b -> Objects.equals(b.getStatus(), BillStatus.SETTLED.getCode()));
        if (hasSettled) {
            return AjaxResult.error("已结算的票据不可取消交票");
        }
        Set<Long> targetIds = bills.stream()
                .filter(b -> Objects.equals(b.getStatus(), BillStatus.SETTLING.getCode()))
                .map(SlReceiptBill::getId)
                .collect(Collectors.toSet());
        if (targetIds.isEmpty()) {
            return AjaxResult.error("所选票据当前不是已交票状态");
        }
        String operatorId = SecurityUtils.getUserId().toString();
        slReceiptBillMapper.resetToUnsettled(targetIds, operatorId);
        reconcileSubmissionRecordsAfterCancel(targetIds);
        return AjaxResult.success("取消交票成功，共 " + targetIds.size() + " 笔");
    }

    @Override
    @Transactional(rollbackFor = {Exception.class, RuntimeException.class})
    public AjaxResult cancelDeliverRecord(Long recordId) {
        if (recordId == null) {
            return AjaxResult.error("参数错误");
        }
        SlReceiptSubmissionRecord record = slReceiptSubmissionRecordMapper.selectById(recordId);
        if (record == null) {
            return AjaxResult.error("未找到该交票记录");
        }
        List<Long> billIds = parseReceiptIds(record.getReceiptIds());
        if (CollectionUtils.isEmpty(billIds)) {
            slReceiptSubmissionRecordMapper.deleteSlReceiptSubmissionRecordById(recordId);
            return AjaxResult.success("交票记录已移除");
        }
        List<SlReceiptBill> bills = slReceiptBillMapper.selectBatchByIds(billIds);
        Set<Long> cancelableIds = bills.stream()
                .filter(b -> Objects.equals(b.getStatus(), BillStatus.SETTLING.getCode()))
                .map(SlReceiptBill::getId)
                .collect(Collectors.toSet());
        if (cancelableIds.isEmpty()) {
            return AjaxResult.error("该交票记录中的票据已全部结算，无法取消交票");
        }
        String operatorId = SecurityUtils.getUserId().toString();
        slReceiptBillMapper.resetToUnsettled(cancelableIds, operatorId);
        reconcileSubmissionRecordsAfterCancel(cancelableIds);
        return AjaxResult.success("取消交票成功，共恢复 " + cancelableIds.size() + " 笔为未交票");
    }

    private void reconcileSubmissionRecordsAfterCancel(Set<Long> cancelledBillIds) {
        if (CollectionUtils.isEmpty(cancelledBillIds)) {
            return;
        }
        List<SlReceiptSubmissionRecord> allRecords = slReceiptSubmissionRecordMapper.listParams(new BillRecordQueryParam(), null);
        if (CollectionUtils.isEmpty(allRecords)) {
            return;
        }
        for (SlReceiptSubmissionRecord record : allRecords) {
            List<Long> recordBillIds = parseReceiptIds(record.getReceiptIds());
            if (CollectionUtils.isEmpty(recordBillIds)) {
                continue;
            }
            boolean touched = recordBillIds.stream().anyMatch(cancelledBillIds::contains);
            if (!touched) {
                continue;
            }
            List<Long> remainIds = recordBillIds.stream()
                    .filter(id -> !cancelledBillIds.contains(id))
                    .distinct()
                    .collect(Collectors.toList());
            if (remainIds.isEmpty()) {
                slReceiptSubmissionRecordMapper.deleteSlReceiptSubmissionRecordById(record.getId());
                continue;
            }
            List<SlReceiptBill> remainBills = slReceiptBillMapper.selectBatchByIds(remainIds);
            if (CollectionUtils.isEmpty(remainBills)) {
                slReceiptSubmissionRecordMapper.deleteSlReceiptSubmissionRecordById(record.getId());
                continue;
            }
            List<Long> validRemainIds = remainBills.stream().map(SlReceiptBill::getId).collect(Collectors.toList());
            int totalTicketCount = sumTicketCount(remainBills);
            BigDecimal totalAmount = sumAmount(remainBills);
            boolean allSettled = remainBills.stream()
                    .allMatch(b -> Objects.equals(b.getStatus(), BillStatus.SETTLED.getCode()));
            record.setReceiptIds(JSONUtil.toJsonStr(validRemainIds));
            record.setReceiptCount(totalTicketCount);
            record.setTotalAmount(totalAmount);
            record.setStatus(allSettled ? BillStatus.SETTLED.getCode() : BillStatus.SETTLING.getCode());
            slReceiptSubmissionRecordMapper.updateSlReceiptSubmissionRecord(record);
        }
    }

    @Override
    public DeliverMerchantSummaryVo deliverMerchantSummary(BillRecordQuery query) {
        DeliverMerchantSummaryVo result = new DeliverMerchantSummaryVo();
        BillRecordQueryParam queryParam = new BillRecordQueryParam();
        if (query != null && StringUtils.isNotBlank(query.getNickName())) {
            List<SysUser> sysUsers = sysUserMapper.likeByName(query.getNickName().trim());
            if (CollectionUtils.isEmpty(sysUsers)) {
                return result;
            }
            queryParam.setUserIds(StreamUtils.toSet(sysUsers, SysUser::getUserId));
        }

        List<SlReceiptSubmissionRecord> records = slReceiptSubmissionRecordMapper.listParams(queryParam, null);
        if (CollectionUtils.isEmpty(records)) {
            return result;
        }

        Set<Long> operatorIds = StreamUtils.toSet(records, SlReceiptSubmissionRecord::getOperatorId);
        Map<Long, String> operatorNameMap = new HashMap<>();
        if (CollectionUtils.isNotEmpty(operatorIds)) {
            UserQueryParam userParam = new UserQueryParam();
            userParam.setUserIds(operatorIds);
            List<SysUser> users = iSysUserService.listParams(userParam, null);
            operatorNameMap = StreamUtils.toMap2(users, SysUser::getUserId, SysUser::getNickName);
        }

        Map<Long, List<Long>> recordBillIdsMap = new LinkedHashMap<>();
        Set<Long> allBillIds = new HashSet<>();
        for (SlReceiptSubmissionRecord record : records) {
            List<Long> ids = parseReceiptIds(record.getReceiptIds());
            if (CollectionUtils.isNotEmpty(ids)) {
                recordBillIdsMap.put(record.getId(), ids);
                allBillIds.addAll(ids);
            }
        }
        if (allBillIds.isEmpty()) {
            return result;
        }

        List<SlReceiptBill> allBills = slReceiptBillMapper.selectBatchByIds(new ArrayList<>(allBillIds));
        if (CollectionUtils.isEmpty(allBills)) {
            return result;
        }
        Map<Long, SlReceiptBill> billMap = StreamUtils.toMap(allBills, SlReceiptBill::getId);

        Set<Long> customerIds = StreamUtils.toSet(allBills, SlReceiptBill::getCustomerId);
        Map<Long, SlCustomer> customerMap = new HashMap<>();
        if (CollectionUtils.isNotEmpty(customerIds)) {
            List<SlCustomer> customers = slCustomerMapper.selectByIds(customerIds);
            customerMap = StreamUtils.toMap(customers, SlCustomer::getId);
        }

        Set<String> regionCodes = allBills.stream()
                .map(SlReceiptBill::getRegionCode)
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.toSet());
        Map<String, String> regionNameMap = new HashMap<>();
        if (CollectionUtils.isNotEmpty(regionCodes)) {
            List<SlRegion> regions = slRegionMapper.selectByCodes(regionCodes);
            regionNameMap = StreamUtils.toMap2(regions, SlRegion::getCode, SlRegion::getName);
        }

        Map<Long, DeliverMerchantSummaryVo.MerchantRowVo> merchantRowMap = new LinkedHashMap<>();
        Map<Long, List<LocalDate>> merchantAllDates = new HashMap<>();
        Map<Long, List<LocalDate>> merchantUnpaidDates = new HashMap<>();
        Map<Long, Set<String>> merchantRemarkSets = new HashMap<>();
        Map<Long, String> finalOperatorMap = operatorNameMap;
        Map<Long, SlCustomer> finalCustomerMap = customerMap;
        Map<String, String> finalRegionMap = regionNameMap;
        DateTimeFormatter dtFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

        for (SlReceiptSubmissionRecord record : records) {
            List<Long> rBillIds = recordBillIdsMap.get(record.getId());
            if (CollectionUtils.isEmpty(rBillIds)) {
                continue;
            }
            List<SlReceiptBill> rBills = rBillIds.stream()
                    .map(billMap::get)
                    .filter(Objects::nonNull)
                    .filter(b -> b.getCustomerId() != null)
                    .collect(Collectors.toList());
            if (rBills.isEmpty()) {
                continue;
            }
            LocalDate recDate = record.getRecordDate() != null
                    ? toLocalDate(record.getRecordDate())
                    : (record.getCreateTime() != null ? toLocalDate(record.getCreateTime()) : LocalDate.now());
            String recDateStr = formatLocalDate(recDate);
            String createTimeStr = record.getCreateTime() != null
                    ? record.getCreateTime().toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime().format(dtFmt)
                    : recDateStr;
            String operatorName = finalOperatorMap.getOrDefault(record.getOperatorId(), "-");
            String recRemark = StringUtils.isNotBlank(record.getRemark()) ? record.getRemark().trim() : "";
            boolean isCustomRemark = StringUtils.isNotBlank(recRemark)
                    && !"批量交票".equals(recRemark)
                    && !"单笔交票".equals(recRemark);

            Map<Long, List<SlReceiptBill>> byCustomer = rBills.stream()
                    .collect(Collectors.groupingBy(SlReceiptBill::getCustomerId, LinkedHashMap::new, Collectors.toList()));

            for (Map.Entry<Long, List<SlReceiptBill>> entry : byCustomer.entrySet()) {
                Long cid = entry.getKey();
                List<SlReceiptBill> cBills = entry.getValue();
                DeliverMerchantSummaryVo.MerchantRowVo row = merchantRowMap.computeIfAbsent(cid, id -> {
                    DeliverMerchantSummaryVo.MerchantRowVo m = new DeliverMerchantSummaryVo.MerchantRowVo();
                    m.setCustomerId(String.valueOf(id));
                    SlCustomer cust = finalCustomerMap.get(id);
                    m.setCustomerName(cust != null && StringUtils.isNotBlank(cust.getName()) ? cust.getName() : "未知商家");
                    String rc = cBills.get(0).getRegionCode();
                    m.setRegionName(StringUtils.isNotBlank(rc) ? finalRegionMap.getOrDefault(rc, "-") : "-");
                    return m;
                });

                List<SlReceiptBill> paidBills = cBills.stream()
                        .filter(b -> Objects.equals(b.getStatus(), BillStatus.SETTLED.getCode()))
                        .collect(Collectors.toList());
                List<SlReceiptBill> unpaidBills = cBills.stream()
                        .filter(b -> !Objects.equals(b.getStatus(), BillStatus.SETTLED.getCode()))
                        .collect(Collectors.toList());

                int batchTicketCount = sumTicketCount(cBills);
                BigDecimal batchTotalAmount = sumAmount(cBills);
                int batchPaidTickets = sumTicketCount(paidBills);
                BigDecimal batchPaidAmount = sumAmount(paidBills);
                int batchUnpaidTickets = sumTicketCount(unpaidBills);
                BigDecimal batchUnpaidAmount = sumAmount(unpaidBills);

                row.setDeliverCount(row.getDeliverCount() + 1);
                row.setTotalBillCount(row.getTotalBillCount() + cBills.size());
                row.setTotalTicketCount(row.getTotalTicketCount() + batchTicketCount);
                row.setTotalAmount(scale2(row.getTotalAmount().add(batchTotalAmount)));
                row.setPaidTicketCount(row.getPaidTicketCount() + batchPaidTickets);
                row.setPaidAmount(scale2(row.getPaidAmount().add(batchPaidAmount)));
                row.setUnpaidBillCount(row.getUnpaidBillCount() + unpaidBills.size());
                row.setUnpaidTicketCount(row.getUnpaidTicketCount() + batchUnpaidTickets);
                row.setUnpaidAmount(scale2(row.getUnpaidAmount().add(batchUnpaidAmount)));

                merchantAllDates.computeIfAbsent(cid, k -> new ArrayList<>()).add(recDate);
                if (!unpaidBills.isEmpty()) {
                    merchantUnpaidDates.computeIfAbsent(cid, k -> new ArrayList<>()).add(recDate);
                }
                if (isCustomRemark) {
                    merchantRemarkSets.computeIfAbsent(cid, k -> new LinkedHashSet<>()).add(recDateStr + "：" + recRemark);
                }

                DeliverMerchantSummaryVo.MerchantBatchVo batch = new DeliverMerchantSummaryVo.MerchantBatchVo();
                batch.setRecordId(String.valueOf(record.getId()));
                batch.setRecordDate(recDateStr);
                batch.setCreateTime(createTimeStr);
                batch.setOperatorName(operatorName);
                batch.setRemark(recRemark);
                batch.setBillCount(cBills.size());
                batch.setTicketCount(batchTicketCount);
                batch.setTotalAmount(scale2(batchTotalAmount));
                batch.setPaidTicketCount(batchPaidTickets);
                batch.setPaidAmount(scale2(batchPaidAmount));
                batch.setUnpaidBillCount(unpaidBills.size());
                batch.setUnpaidTicketCount(batchUnpaidTickets);
                batch.setUnpaidAmount(scale2(batchUnpaidAmount));
                batch.setStatus(unpaidBills.isEmpty() ? BillStatus.SETTLED.getCode() : BillStatus.SETTLING.getCode());
                batch.setUnpaidBillIds(unpaidBills.stream().map(b -> String.valueOf(b.getId())).collect(Collectors.toList()));
                batch.setAllBillIds(cBills.stream().map(b -> String.valueOf(b.getId())).collect(Collectors.toList()));
                row.getBatches().add(batch);
            }
        }

        LocalDate today = LocalDate.now();
        String customerKeyword = (query != null && StringUtils.isNotBlank(query.getCustomerName()))
                ? query.getCustomerName().trim().toLowerCase() : null;
        Integer statusFilter = query != null ? query.getStatus() : null;

        List<DeliverMerchantSummaryVo.MerchantRowVo> filteredRows = new ArrayList<>();
        DeliverMerchantSummaryVo.SummaryVo summary = new DeliverMerchantSummaryVo.SummaryVo();

        for (Map.Entry<Long, DeliverMerchantSummaryVo.MerchantRowVo> entry : merchantRowMap.entrySet()) {
            Long cid = entry.getKey();
            DeliverMerchantSummaryVo.MerchantRowVo row = entry.getValue();
            List<LocalDate> allDates = merchantAllDates.getOrDefault(cid, Collections.emptyList());
            List<LocalDate> unpaidDates = merchantUnpaidDates.getOrDefault(cid, Collections.emptyList());
            if (!allDates.isEmpty()) {
                LocalDate minAll = allDates.stream().min(LocalDate::compareTo).get();
                LocalDate maxAll = allDates.stream().max(LocalDate::compareTo).get();
                row.setEarliestDeliverTime(formatLocalDate(minAll));
                row.setLatestDeliverTime(formatLocalDate(maxAll));
            }
            if (!unpaidDates.isEmpty()) {
                LocalDate minUnpaid = unpaidDates.stream().min(LocalDate::compareTo).get();
                row.setEarliestUnpaidTime(formatLocalDate(minUnpaid));
                row.setUnpaidDays((int) ChronoUnit.DAYS.between(minUnpaid, today));
                row.setStatus(BillStatus.SETTLING.getCode());
            } else {
                row.setEarliestUnpaidTime("");
                row.setUnpaidDays(0);
                row.setStatus(BillStatus.SETTLED.getCode());
            }
            Set<String> rSet = merchantRemarkSets.get(cid);
            if (rSet != null) {
                row.setRemarks(new ArrayList<>(rSet));
            }
            row.getBatches().sort(Comparator.comparing(DeliverMerchantSummaryVo.MerchantBatchVo::getRecordDate, Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(DeliverMerchantSummaryVo.MerchantBatchVo::getCreateTime, Comparator.nullsLast(Comparator.reverseOrder())));

            if (customerKeyword != null && !row.getCustomerName().toLowerCase().contains(customerKeyword)) {
                continue;
            }
            if (statusFilter != null && !Objects.equals(row.getStatus(), statusFilter)) {
                continue;
            }
            filteredRows.add(row);

            summary.setMerchantCount(summary.getMerchantCount() + 1);
            if (Objects.equals(row.getStatus(), BillStatus.SETTLING.getCode())) {
                summary.setPendingMerchantCount(summary.getPendingMerchantCount() + 1);
            }
            summary.setTotalDeliverTimes(summary.getTotalDeliverTimes() + row.getDeliverCount());
            summary.setUnpaidBillCount(summary.getUnpaidBillCount() + row.getUnpaidBillCount());
            summary.setUnpaidTicketCount(summary.getUnpaidTicketCount() + row.getUnpaidTicketCount());
            summary.setUnpaidAmount(scale2(summary.getUnpaidAmount().add(row.getUnpaidAmount())));
            summary.setPaidTicketCount(summary.getPaidTicketCount() + row.getPaidTicketCount());
            summary.setPaidAmount(scale2(summary.getPaidAmount().add(row.getPaidAmount())));
        }

        String sortMode = (query != null && StringUtils.isNotBlank(query.getSortMode()))
                ? query.getSortMode().trim() : "unpaidAmount_desc";
        filteredRows.sort(buildMerchantRowComparator(sortMode));

        result.setSummary(summary);
        result.setRows(filteredRows);
        result.setTotal((long) filteredRows.size());
        return result;
    }

    private Comparator<DeliverMerchantSummaryVo.MerchantRowVo> buildMerchantRowComparator(String sortMode) {
        Comparator<DeliverMerchantSummaryVo.MerchantRowVo> byEarliestAsc = (a, b) -> {
            String da = StringUtils.isNotBlank(a.getEarliestUnpaidTime()) ? a.getEarliestUnpaidTime()
                    : (StringUtils.isNotBlank(a.getEarliestDeliverTime()) ? a.getEarliestDeliverTime() : "9999-99-99");
            String db = StringUtils.isNotBlank(b.getEarliestUnpaidTime()) ? b.getEarliestUnpaidTime()
                    : (StringUtils.isNotBlank(b.getEarliestDeliverTime()) ? b.getEarliestDeliverTime() : "9999-99-99");
            return da.compareTo(db);
        };
        Comparator<DeliverMerchantSummaryVo.MerchantRowVo> byLatestDesc = (a, b) -> {
            String da = StringUtils.isNotBlank(a.getLatestDeliverTime()) ? a.getLatestDeliverTime() : "0000-00-00";
            String db = StringUtils.isNotBlank(b.getLatestDeliverTime()) ? b.getLatestDeliverTime() : "0000-00-00";
            return db.compareTo(da);
        };
        switch (sortMode) {
            case "unpaidAmount_asc":
                return Comparator.comparing(DeliverMerchantSummaryVo.MerchantRowVo::getUnpaidAmount)
                        .thenComparing(byEarliestAsc);
            case "totalAmount_desc":
                return Comparator.comparing(DeliverMerchantSummaryVo.MerchantRowVo::getTotalAmount).reversed()
                        .thenComparing(byEarliestAsc);
            case "time_asc":
                return Comparator.<DeliverMerchantSummaryVo.MerchantRowVo, Integer>comparing(r -> Objects.equals(r.getStatus(), BillStatus.SETTLING.getCode()) ? 0 : 1)
                        .thenComparing(byEarliestAsc)
                        .thenComparing(Comparator.comparing(DeliverMerchantSummaryVo.MerchantRowVo::getUnpaidAmount).reversed());
            case "time_desc":
                return byLatestDesc
                        .thenComparing(Comparator.comparing(DeliverMerchantSummaryVo.MerchantRowVo::getUnpaidAmount).reversed());
            case "deliverCount_desc":
                return Comparator.comparing(DeliverMerchantSummaryVo.MerchantRowVo::getDeliverCount).reversed()
                        .thenComparing(Comparator.comparing(DeliverMerchantSummaryVo.MerchantRowVo::getUnpaidAmount).reversed());
            case "unpaidAmount_desc":
            default:
                return Comparator.comparing(DeliverMerchantSummaryVo.MerchantRowVo::getUnpaidAmount).reversed()
                        .thenComparing(byEarliestAsc);
        }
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
            List<SlReceiptBill> bills = StreamUtils.toList(billItemIds, billMap::get).stream()
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
            List<SlReceiptBill> settledBills = StreamUtils.filter(bills, bill -> Objects.equals(bill.getStatus(), BillStatus.SETTLED.getCode()));
            BigDecimal settledAmount = sumAmount(settledBills);
            Integer settledCount = sumTicketCount(settledBills);
            Integer totalCount = sumTicketCount(bills);
            //根据billids获取customer名称
            String nameCollect = billItemIds.stream()
                    .map(billNameMap::get)
                    .filter(StringUtils::isNotBlank)
                    .distinct()  // 去除重复的名称
                    .collect(Collectors.joining(","));
            slReceiptSubmissionRecord.setDesc(nameCollect);
            slReceiptSubmissionRecord.setSettledAmount(settledAmount);
            slReceiptSubmissionRecord.setSettledCount(settledCount);
            slReceiptSubmissionRecord.setReceiptCount(totalCount);

            int status = !bills.isEmpty() && settledBills.size() == bills.size() ? BillStatus.SETTLED.getCode() : BillStatus.SETTLING.getCode();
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
        slReceiptBillMapper.updateSettledStatus(Sets.newHashSet(req.getIds()), BillStatus.SETTLED.getCode(), LocalDate.now());

        if(CollectionUtils.isNotEmpty(list)){
            List<SlReceiptBill> slReceiptBills = slReceiptBillMapper.selectBatchByIds(list);
            List<SlReceiptBill> notSettledBills = StreamUtils.filter(slReceiptBills, bill -> !bill.getStatus().equals(BillStatus.SETTLED.getCode()));
            if(CollectionUtils.isEmpty(notSettledBills)){
                record.setStatus(BillStatus.SETTLED.getCode());
                slReceiptSubmissionRecordMapper.updateSlReceiptSubmissionRecord(record);
            }
        }

    }

    @Override
    @Transactional(rollbackFor = {Exception.class, RuntimeException.class})
    public AjaxResult quickPay(IdsReq req) {
        if (req == null || CollectionUtils.isEmpty(req.getIds())) {
            return AjaxResult.error("请选择需要确认打款的票据");
        }
        List<SlReceiptBill> bills = slReceiptBillMapper.selectBatchByIds(req.getIds());
        if (CollectionUtils.isEmpty(bills)) {
            return AjaxResult.error("未找到对应的票据记录");
        }
        Set<Long> targetIds = bills.stream()
                .filter(b -> !Objects.equals(b.getStatus(), BillStatus.SETTLED.getCode()))
                .map(SlReceiptBill::getId)
                .collect(Collectors.toSet());
        if (targetIds.isEmpty()) {
            return AjaxResult.error("所选票据均已完成打款结算");
        }
        LocalDate payDate = req.getPaidTime() != null ? req.getPaidTime() : LocalDate.now();
        slReceiptBillMapper.updateSettledStatus(targetIds, BillStatus.SETTLED.getCode(), payDate);

        // 同步刷新包含这些票据的交票记录状态，确保与交票记录及首页提醒一致
        BillRecordQueryParam recordParam = new BillRecordQueryParam();
        recordParam.setStatusSet(Sets.newHashSet(BillStatus.SETTLING.getCode()));
        List<SlReceiptSubmissionRecord> openRecords = slReceiptSubmissionRecordMapper.listParams(recordParam, null);
        if (CollectionUtils.isNotEmpty(openRecords)) {
            for (SlReceiptSubmissionRecord record : openRecords) {
                List<Long> recordBillIds = parseReceiptIds(record.getReceiptIds());
                if (CollectionUtils.isEmpty(recordBillIds)) {
                    continue;
                }
                boolean touched = recordBillIds.stream().anyMatch(targetIds::contains);
                if (!touched) {
                    continue;
                }
                List<SlReceiptBill> recordBills = slReceiptBillMapper.selectBatchByIds(recordBillIds);
                boolean allSettled = CollectionUtils.isNotEmpty(recordBills)
                        && recordBills.stream().allMatch(b -> Objects.equals(b.getStatus(), BillStatus.SETTLED.getCode()));
                if (allSettled) {
                    record.setStatus(BillStatus.SETTLED.getCode());
                    slReceiptSubmissionRecordMapper.updateSlReceiptSubmissionRecord(record);
                }
            }
        }
        return AjaxResult.success("已确认打款 " + targetIds.size() + " 笔票据");
    }

    @Override
    @Transactional(rollbackFor = {Exception.class, RuntimeException.class})
    public AjaxResult cancelPay(IdsReq req) {
        if (req == null || CollectionUtils.isEmpty(req.getIds())) {
            return AjaxResult.error("请选择需要取消确认打款的票据");
        }
        List<SlReceiptBill> bills = slReceiptBillMapper.selectBatchByIds(req.getIds());
        if (CollectionUtils.isEmpty(bills)) {
            return AjaxResult.error("未找到对应的票据记录");
        }
        Set<Long> targetIds = bills.stream()
                .filter(b -> Objects.equals(b.getStatus(), BillStatus.SETTLED.getCode())
                        || (Objects.equals(b.getStatus(), BillStatus.SETTLING.getCode())
                            && b.getPaidAmount() != null
                            && b.getPaidAmount().compareTo(BigDecimal.ZERO) > 0))
                .map(SlReceiptBill::getId)
                .collect(Collectors.toSet());
        if (targetIds.isEmpty()) {
            return AjaxResult.error("所选票据均未打款，无需取消");
        }
        slReceiptBillMapper.cancelSettledStatus(targetIds, BillStatus.SETTLING.getCode(), String.valueOf(SecurityUtils.getUserId()));

        // 同步将包含这些票据的已结算交票记录恢复为待打款状态
        BillRecordQueryParam recordParam = new BillRecordQueryParam();
        recordParam.setStatusSet(Sets.newHashSet(BillStatus.SETTLED.getCode()));
        List<SlReceiptSubmissionRecord> settledRecords = slReceiptSubmissionRecordMapper.listParams(recordParam, null);
        if (CollectionUtils.isNotEmpty(settledRecords)) {
            for (SlReceiptSubmissionRecord record : settledRecords) {
                List<Long> recordBillIds = parseReceiptIds(record.getReceiptIds());
                if (CollectionUtils.isEmpty(recordBillIds)) {
                    continue;
                }
                boolean touched = recordBillIds.stream().anyMatch(targetIds::contains);
                if (!touched) {
                    continue;
                }
                record.setStatus(BillStatus.SETTLING.getCode());
                slReceiptSubmissionRecordMapper.updateSlReceiptSubmissionRecord(record);
            }
        }
        return AjaxResult.success("已取消确认打款 " + targetIds.size() + " 笔票据，已恢复为待打款状态");
    }

    @Override
    @Transactional(rollbackFor = {Exception.class, RuntimeException.class})
    public AjaxResult partialPay(IdsReq req) {
        if (req == null || CollectionUtils.isEmpty(req.getIds())) {
            return AjaxResult.error("请选择需要部分打款的票据");
        }
        if (req.getPaidAmount() == null || req.getPaidAmount().compareTo(BigDecimal.ZERO) <= 0) {
            return AjaxResult.error("请输入大于 0 的打款金额");
        }
        Long billId = req.getIds().get(0);
        SlReceiptBill bill = slReceiptBillMapper.selectSlReceiptBillById(billId);
        if (bill == null) {
            return AjaxResult.error("未找到对应的票据记录");
        }
        if (Objects.equals(bill.getStatus(), BillStatus.SETTLED.getCode())) {
            return AjaxResult.error("该票据已全部结清，无需重复打款");
        }
        BigDecimal totalAmt = bill.getAmount() == null ? BigDecimal.ZERO : scale2(bill.getAmount());
        BigDecimal prevPaid = bill.getPaidAmount() == null ? BigDecimal.ZERO : scale2(bill.getPaidAmount());
        BigDecimal addAmt = scale2(req.getPaidAmount());
        BigDecimal remaining = scale2(totalAmt.subtract(prevPaid));
        if (addAmt.compareTo(remaining) > 0) {
            return AjaxResult.error("本次打款金额不能超过剩余待打款金额（¥" + remaining.toPlainString() + "）");
        }
        BigDecimal newPaid = scale2(prevPaid.add(addAmt));
        boolean fullySettled = newPaid.compareTo(totalAmt) >= 0;
        int newStatus = fullySettled ? BillStatus.SETTLED.getCode() : BillStatus.SETTLING.getCode();
        LocalDate payDate = req.getPaidTime() != null ? req.getPaidTime() : LocalDate.now();

        StringBuilder logEntry = new StringBuilder();
        logEntry.append(payDate).append(fullySettled ? " 结清尾款 ¥" : " 部分打款 ¥").append(addAmt.toPlainString());
        if (StringUtils.isNotBlank(req.getRemark())) {
            logEntry.append("（").append(req.getRemark().trim()).append("）");
        }
        String mergedRemark = StringUtils.isNotBlank(bill.getRemark())
                ? bill.getRemark().trim() + "\n" + logEntry
                : logEntry.toString();
        if (mergedRemark.length() > 490) {
            mergedRemark = mergedRemark.substring(mergedRemark.length() - 490);
        }

        slReceiptBillMapper.updatePartialPay(
                billId,
                newStatus,
                newPaid,
                payDate,
                mergedRemark,
                String.valueOf(SecurityUtils.getUserId())
        );

        if (fullySettled) {
            Set<Long> settledIdSet = Collections.singleton(billId);
            BillRecordQueryParam recordParam = new BillRecordQueryParam();
            recordParam.setStatusSet(Sets.newHashSet(BillStatus.SETTLING.getCode()));
            List<SlReceiptSubmissionRecord> openRecords = slReceiptSubmissionRecordMapper.listParams(recordParam, null);
            if (CollectionUtils.isNotEmpty(openRecords)) {
                for (SlReceiptSubmissionRecord record : openRecords) {
                    List<Long> recordBillIds = parseReceiptIds(record.getReceiptIds());
                    if (CollectionUtils.isEmpty(recordBillIds) || recordBillIds.stream().noneMatch(settledIdSet::contains)) {
                        continue;
                    }
                    List<SlReceiptBill> recordBills = slReceiptBillMapper.selectBatchByIds(recordBillIds);
                    boolean allSettled = CollectionUtils.isNotEmpty(recordBills)
                            && recordBills.stream().allMatch(b -> Objects.equals(b.getStatus(), BillStatus.SETTLED.getCode()));
                    if (allSettled) {
                        record.setStatus(BillStatus.SETTLED.getCode());
                        slReceiptSubmissionRecordMapper.updateSlReceiptSubmissionRecord(record);
                    }
                }
            }
            return AjaxResult.success("已结清该笔票据（累计打款 ¥" + newPaid.toPlainString() + "）");
        }
        BigDecimal afterRemaining = scale2(totalAmt.subtract(newPaid));
        return AjaxResult.success("已登记部分打款 ¥" + addAmt.toPlainString() + "，累计已打 ¥" + newPaid.toPlainString() + "，剩余待付 ¥" + afterRemaining.toPlainString());
    }

    @Override
    @Transactional(rollbackFor = {Exception.class, RuntimeException.class})
    public AjaxResult updateRemark(IdsReq req) {
        if (req == null || CollectionUtils.isEmpty(req.getIds())) {
            return AjaxResult.error("请选择需要修改备注的票据");
        }
        Long billId = req.getIds().get(0);
        SlReceiptBill bill = slReceiptBillMapper.selectSlReceiptBillById(billId);
        if (bill == null) {
            return AjaxResult.error("未找到对应的票据记录");
        }
        String remark = req.getRemark() == null ? "" : req.getRemark().trim();
        if (remark.length() > 490) {
            remark = remark.substring(0, 490);
        }
        slReceiptBillMapper.updateBillRemark(billId, remark, String.valueOf(SecurityUtils.getUserId()));
        return AjaxResult.success("备注已保存");
    }

    @Override
    public MerchantMonthlyTicketOverviewVo merchantMonthlyOverview(String customerName, String regionCode,
                                                                   String monthRange, String statusFilter,
                                                                   boolean onlyUnsettled) {
        MerchantMonthlyTicketOverviewVo overview = new MerchantMonthlyTicketOverviewVo();

        BillQueryParam queryParam = new BillQueryParam();
        if (StringUtils.isNotBlank(regionCode)) {
            queryParam.setRegionCode(regionCode.trim());
        }
        if (StringUtils.isNotBlank(customerName)) {
            List<SlCustomer> matchedCustomers = slCustomerMapper.likeByName(customerName.trim());
            if (CollectionUtils.isEmpty(matchedCustomers)) {
                return overview;
            }
            queryParam.setCustomerIds(StreamUtils.toSet(matchedCustomers, SlCustomer::getId));
        }

        List<SlReceiptBill> rawBills = slReceiptBillMapper.listParams(queryParam, null);
        if (CollectionUtils.isEmpty(rawBills)) {
            return overview;
        }
        List<SlReceiptBillVo> allBillVos = translateVo(rawBills);
        DateTimeFormatter ymFmt = DateTimeFormatter.ofPattern("yyyy-MM");

        // 提取全部有票据数据的月份（最新靠左，降序排列）
        List<String> allMonths = allBillVos.stream()
                .filter(b -> b.getDate() != null)
                .map(b -> toLocalDate(b.getDate()).format(ymFmt))
                .distinct()
                .sorted(Comparator.reverseOrder())
                .collect(Collectors.toList());
        overview.setAllMonths(allMonths);

        List<String> visibleMonths = resolveVisibleMonths(allMonths, monthRange);
        overview.setMonths(visibleMonths);
        Set<String> visibleMonthSet = new HashSet<>(visibleMonths);

        // 按商家聚合可见月份内的票据
        Map<Long, List<SlReceiptBillVo>> byCustomer = allBillVos.stream()
                .filter(b -> b.getCustomerId() != null && b.getDate() != null)
                .filter(b -> visibleMonthSet.contains(toLocalDate(b.getDate()).format(ymFmt)))
                .collect(Collectors.groupingBy(SlReceiptBillVo::getCustomerId, LinkedHashMap::new, Collectors.toList()));

        List<MerchantMonthlyTicketOverviewVo.MerchantRowVo> merchantRows = new ArrayList<>();
        for (Map.Entry<Long, List<SlReceiptBillVo>> entry : byCustomer.entrySet()) {
            List<SlReceiptBillVo> customerBills = entry.getValue();
            if (CollectionUtils.isEmpty(customerBills)) {
                continue;
            }
            SlReceiptBillVo sample = customerBills.get(0);
            MerchantMonthlyTicketOverviewVo.MerchantRowVo row = new MerchantMonthlyTicketOverviewVo.MerchantRowVo();
            row.setCustomerId(String.valueOf(entry.getKey()));
            row.setCustomerName(StringUtils.isNotBlank(sample.getCustomerName()) ? sample.getCustomerName() : "未知商家");
            row.setRegionCode(sample.getRegionCode());
            row.setRegionName(StringUtils.isNotBlank(sample.getRegionName()) ? sample.getRegionName() : "-");

            Map<String, List<SlReceiptBillVo>> byMonth = customerBills.stream()
                    .collect(Collectors.groupingBy(b -> toLocalDate(b.getDate()).format(ymFmt)));

            boolean hasUnsubmitted = false;
            boolean hasUnpaid = false;

            for (String ym : visibleMonths) {
                List<SlReceiptBillVo> monthBills = byMonth.get(ym);
                if (CollectionUtils.isEmpty(monthBills)) {
                    continue;
                }
                monthBills.sort((a, b) -> {
                    if (a.getDate() == null && b.getDate() == null) return 0;
                    if (a.getDate() == null) return 1;
                    if (b.getDate() == null) return -1;
                    return b.getDate().compareTo(a.getDate());
                });

                MerchantMonthlyTicketOverviewVo.MonthCellVo cell = buildMonthCell(ym, monthBills);
                row.getMonthMap().put(ym, cell);

                row.setTotalCount(row.getTotalCount() + cell.getTotalCount());
                row.setTotalAmount(row.getTotalAmount().add(cell.getTotalAmount()));
                row.setUnsubmittedCount(row.getUnsubmittedCount() + cell.getUnsubmittedCount());
                row.setUnsubmittedAmount(row.getUnsubmittedAmount().add(cell.getUnsubmittedAmount()));
                row.setUnpaidCount(row.getUnpaidCount() + cell.getUnpaidCount());
                row.setUnpaidAmount(row.getUnpaidAmount().add(cell.getUnpaidAmount()));
                row.setPaidCount(row.getPaidCount() + cell.getPaidCount());
                row.setPaidAmount(row.getPaidAmount().add(cell.getPaidAmount()));
                row.setUnsettledCount(row.getUnsettledCount() + cell.getUnsettledCount());
                row.setUnsettledAmount(row.getUnsettledAmount().add(cell.getUnsettledAmount()));

                if (cell.getUnsubmittedCount() > 0) {
                    hasUnsubmitted = true;
                }
                if (cell.getUnpaidCount() > 0) {
                    hasUnpaid = true;
                }
            }

            if (row.getMonthMap().isEmpty()) {
                continue;
            }
            if (onlyUnsettled && row.getUnsettledAmount().compareTo(BigDecimal.ZERO) <= 0 && row.getUnsettledCount() <= 0) {
                continue;
            }
            if ("unsubmitted".equalsIgnoreCase(statusFilter) && !hasUnsubmitted) {
                continue;
            }
            if ("unpaid".equalsIgnoreCase(statusFilter) && !hasUnpaid) {
                continue;
            }
            if ("paid".equalsIgnoreCase(statusFilter) && (row.getUnsettledAmount().compareTo(BigDecimal.ZERO) > 0 || row.getUnsettledCount() > 0)) {
                continue;
            }

            row.setTotalAmount(scale2(row.getTotalAmount()));
            row.setUnsubmittedAmount(scale2(row.getUnsubmittedAmount()));
            row.setUnpaidAmount(scale2(row.getUnpaidAmount()));
            row.setPaidAmount(scale2(row.getPaidAmount()));
            row.setUnsettledAmount(scale2(row.getUnsettledAmount()));
            merchantRows.add(row);
        }

        // 默认按未打款/未结清金额降序排列
        merchantRows.sort((a, b) -> {
            int cmp = b.getUnsettledAmount().compareTo(a.getUnsettledAmount());
            if (cmp != 0) return cmp;
            int cntCmp = Integer.compare(b.getUnsettledCount(), a.getUnsettledCount());
            if (cntCmp != 0) return cntCmp;
            int totalCmp = b.getTotalAmount().compareTo(a.getTotalAmount());
            if (totalCmp != 0) return totalCmp;
            return a.getCustomerName().compareTo(b.getCustomerName());
        });

        MerchantMonthlyTicketOverviewVo.SummaryVo summary = new MerchantMonthlyTicketOverviewVo.SummaryVo();
        summary.setMerchantCount(merchantRows.size());
        for (MerchantMonthlyTicketOverviewVo.MerchantRowVo row : merchantRows) {
            summary.setUnsettledAmount(summary.getUnsettledAmount().add(row.getUnsettledAmount()));
            summary.setUnsettledCount(summary.getUnsettledCount() + row.getUnsettledCount());
            summary.setUnsubmittedAmount(summary.getUnsubmittedAmount().add(row.getUnsubmittedAmount()));
            summary.setUnsubmittedCount(summary.getUnsubmittedCount() + row.getUnsubmittedCount());
            summary.setUnpaidAmount(summary.getUnpaidAmount().add(row.getUnpaidAmount()));
            summary.setUnpaidCount(summary.getUnpaidCount() + row.getUnpaidCount());
            summary.setPaidAmount(summary.getPaidAmount().add(row.getPaidAmount()));
            summary.setPaidCount(summary.getPaidCount() + row.getPaidCount());
        }
        summary.setUnsettledAmount(scale2(summary.getUnsettledAmount()));
        summary.setUnsubmittedAmount(scale2(summary.getUnsubmittedAmount()));
        summary.setUnpaidAmount(scale2(summary.getUnpaidAmount()));
        summary.setPaidAmount(scale2(summary.getPaidAmount()));

        overview.setSummary(summary);
        overview.setRows(merchantRows);
        return overview;
    }

    @Override
    public void exportMerchantMonthlyOverview(String customerName, String regionCode,
                                              String monthRange, String statusFilter,
                                              boolean onlyUnsettled, OutputStream outputStream) throws IOException {
        MerchantMonthlyTicketOverviewVo overview = merchantMonthlyOverview(
                customerName, regionCode, monthRange, statusFilter, onlyUnsettled);
        List<String> months = overview.getMonths();

        try (XSSFWorkbook wb = new XSSFWorkbook()) {
            Sheet sheet = wb.createSheet("商家月度票据总览");

            CellStyle headerStyle = wb.createCellStyle();
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            headerStyle.setFillForegroundColor(IndexedColors.PALE_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            setThinBorder(headerStyle);
            Font headerFont = wb.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);

            CellStyle textStyle = wb.createCellStyle();
            textStyle.setAlignment(HorizontalAlignment.LEFT);
            textStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            textStyle.setWrapText(true);
            setThinBorder(textStyle);

            CellStyle numStyle = wb.createCellStyle();
            numStyle.setAlignment(HorizontalAlignment.RIGHT);
            numStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            setThinBorder(numStyle);

            Row header = sheet.createRow(0);
            header.setHeightInPoints(26);
            String[] fixedCols = {"商家名称", "地区", "未结清张数", "未结清金额(元)", "未交票张数", "已交待打款张数", "已打款张数"};
            for (int i = 0; i < fixedCols.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(fixedCols[i]);
                cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(i, i == 0 ? 24 * 256 : 15 * 256);
            }
            for (int i = 0; i < months.size(); i++) {
                int colIdx = fixedCols.length + i;
                Cell cell = header.createCell(colIdx);
                cell.setCellValue(months.get(i));
                cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(colIdx, 26 * 256);
            }

            int rIdx = 1;
            for (MerchantMonthlyTicketOverviewVo.MerchantRowVo mRow : overview.getRows()) {
                Row row = sheet.createRow(rIdx++);
                row.setHeightInPoints(34);
                Cell c0 = row.createCell(0);
                c0.setCellValue(mRow.getCustomerName());
                c0.setCellStyle(textStyle);

                Cell c1 = row.createCell(1);
                c1.setCellValue(mRow.getRegionName());
                c1.setCellStyle(textStyle);

                Cell c2 = row.createCell(2);
                c2.setCellValue(mRow.getUnsettledCount());
                c2.setCellStyle(numStyle);

                Cell c3 = row.createCell(3);
                c3.setCellValue(mRow.getUnsettledAmount().doubleValue());
                c3.setCellStyle(numStyle);

                Cell c4 = row.createCell(4);
                c4.setCellValue(mRow.getUnsubmittedCount());
                c4.setCellStyle(numStyle);

                Cell c5 = row.createCell(5);
                c5.setCellValue(mRow.getUnpaidCount());
                c5.setCellStyle(numStyle);

                Cell c6 = row.createCell(6);
                c6.setCellValue(mRow.getPaidCount());
                c6.setCellStyle(numStyle);

                for (int i = 0; i < months.size(); i++) {
                    String ym = months.get(i);
                    Cell mc = row.createCell(fixedCols.length + i);
                    mc.setCellStyle(textStyle);
                    MerchantMonthlyTicketOverviewVo.MonthCellVo cellVo = mRow.getMonthMap().get(ym);
                    if (cellVo == null) {
                        mc.setCellValue("");
                    } else {
                        mc.setCellValue(formatExportCellText(cellVo));
                    }
                }
            }

            sheet.createFreezePane(4, 1);
            wb.write(outputStream);
            outputStream.flush();
        }
    }

    private List<String> resolveVisibleMonths(List<String> allMonths, String monthRange) {
        if (CollectionUtils.isEmpty(allMonths) || StringUtils.isBlank(monthRange) || "all".equalsIgnoreCase(monthRange)) {
            return allMonths;
        }
        if ("recent3".equalsIgnoreCase(monthRange)) {
            return allMonths.subList(0, Math.min(3, allMonths.size()));
        }
        if ("recent6".equalsIgnoreCase(monthRange)) {
            return allMonths.subList(0, Math.min(6, allMonths.size()));
        }
        if (monthRange.matches("^\\d{4}$")) {
            String prefix = monthRange + "-";
            return allMonths.stream().filter(m -> m.startsWith(prefix)).collect(Collectors.toList());
        }
        return allMonths;
    }

    private MerchantMonthlyTicketOverviewVo.MonthCellVo buildMonthCell(String ym, List<SlReceiptBillVo> bills) {
        MerchantMonthlyTicketOverviewVo.MonthCellVo cell = new MerchantMonthlyTicketOverviewVo.MonthCellVo();
        cell.setMonth(ym);
        cell.setBills(bills);

        int totalCount = 0;
        BigDecimal totalAmt = BigDecimal.ZERO;
        int unsubCount = 0;
        BigDecimal unsubAmt = BigDecimal.ZERO;
        int unpaidCount = 0;
        BigDecimal unpaidAmt = BigDecimal.ZERO;
        int paidCount = 0;
        BigDecimal paidAmt = BigDecimal.ZERO;
        boolean hasPartialPaid = false;

        Set<String> outDates = new TreeSet<>(Comparator.reverseOrder());
        Set<String> paidDates = new TreeSet<>(Comparator.reverseOrder());

        for (SlReceiptBillVo b : bills) {
            int cnt = b.getTicketCount() == null ? 0 : b.getTicketCount();
            BigDecimal amt = b.getAmount() == null ? BigDecimal.ZERO : b.getAmount();
            totalCount += cnt;
            totalAmt = totalAmt.add(amt);

            if (b.getOutTicketTime() != null) {
                outDates.add(b.getOutTicketTime().toString());
            }
            if (b.getPaidTime() != null) {
                paidDates.add(b.getPaidTime().toString());
            }

            int st = b.getStatus() == null ? BillStatus.UNSETTLED.getCode() : b.getStatus();
            if (st == BillStatus.UNSETTLED.getCode()) {
                unsubCount += cnt;
                unsubAmt = unsubAmt.add(amt);
            } else if (st == BillStatus.SETTLING.getCode()) {
                BigDecimal paidPart = (b.getPaidAmount() != null && b.getPaidAmount().compareTo(BigDecimal.ZERO) > 0)
                        ? b.getPaidAmount().min(amt)
                        : BigDecimal.ZERO;
                BigDecimal remainPart = amt.subtract(paidPart);
                if (paidPart.compareTo(BigDecimal.ZERO) > 0) {
                    hasPartialPaid = true;
                    paidAmt = paidAmt.add(paidPart);
                }
                unpaidCount += cnt;
                unpaidAmt = unpaidAmt.add(remainPart);
            } else {
                paidCount += cnt;
                paidAmt = paidAmt.add(amt);
            }
        }

        cell.setTotalCount(totalCount);
        cell.setTotalAmount(scale2(totalAmt));
        cell.setUnsubmittedCount(unsubCount);
        cell.setUnsubmittedAmount(scale2(unsubAmt));
        cell.setUnpaidCount(unpaidCount);
        cell.setUnpaidAmount(scale2(unpaidAmt));
        cell.setPaidCount(paidCount);
        cell.setPaidAmount(scale2(paidAmt));
        cell.setUnsettledCount(unsubCount + unpaidCount);
        cell.setUnsettledAmount(scale2(unsubAmt.add(unpaidAmt)));

        if (!outDates.isEmpty()) {
            cell.setLatestOutTime(outDates.iterator().next());
            cell.setMultiOut(outDates.size() > 1);
        }
        if (!paidDates.isEmpty()) {
            cell.setLatestPaidTime(paidDates.iterator().next());
        }

        if (unsubCount == totalCount) {
            cell.setCellKind("unsubmitted");
        } else if (paidCount == totalCount) {
            cell.setCellKind("paid");
        } else if (unsubCount > 0) {
            cell.setCellKind("partial_sub");
        } else if (paidCount > 0 || hasPartialPaid) {
            cell.setCellKind("partial_pay");
        } else {
            cell.setCellKind("unpaid");
        }
        return cell;
    }

    private String formatExportCellText(MerchantMonthlyTicketOverviewVo.MonthCellVo cell) {
        StringBuilder sb = new StringBuilder();
        sb.append(cell.getTotalCount()).append("张 / ¥").append(cell.getTotalAmount().toPlainString()).append("\n");
        String kind = cell.getCellKind();
        if ("unsubmitted".equals(kind)) {
            sb.append("未交票");
        } else if ("unpaid".equals(kind)) {
            sb.append("已交待打款");
            if (StringUtils.isNotBlank(cell.getLatestOutTime())) {
                sb.append(" (交").append(cell.getLatestOutTime()).append(")");
            }
        } else if ("paid".equals(kind)) {
            sb.append("已打款");
            if (StringUtils.isNotBlank(cell.getLatestOutTime())) {
                sb.append(" 交").append(cell.getLatestOutTime());
            }
            if (StringUtils.isNotBlank(cell.getLatestPaidTime())) {
                sb.append(" 结").append(cell.getLatestPaidTime());
            }
        } else if ("partial_sub".equals(kind)) {
            int subCnt = cell.getUnpaidCount() + cell.getPaidCount();
            sb.append("部分交票(").append(subCnt).append("/").append(cell.getTotalCount()).append(")");
            if (StringUtils.isNotBlank(cell.getLatestOutTime())) {
                sb.append(" 交").append(cell.getLatestOutTime());
            }
        } else {
            sb.append("部分打款(").append(cell.getPaidCount()).append("/").append(cell.getTotalCount()).append(")");
            if (StringUtils.isNotBlank(cell.getLatestOutTime())) {
                sb.append(" 交").append(cell.getLatestOutTime());
            }
        }
        return sb.toString();
    }

    private BigDecimal scale2(BigDecimal val) {
        return val == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : val.setScale(2, RoundingMode.HALF_UP);
    }

    private void setThinBorder(CellStyle style) {
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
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
        if (Objects.equals(status, BillStatus.SETTLED.getCode()) && slReceiptBill.getPaidTime() == null) {
            slReceiptBill.setPaidTime(LocalDate.now());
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
