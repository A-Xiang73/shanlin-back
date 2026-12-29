package com.ruoyi.system.service;

import java.io.IOException;
import java.io.OutputStream;
import java.util.List;

import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.query.PageQuery;
import com.ruoyi.system.domain.SlReceiptBill;
import com.ruoyi.system.domain.SlReceiptSubmissionRecord;
import com.ruoyi.system.domain.page.BillPageQuery;
import com.ruoyi.system.domain.query.req.BillRecordQuery;
import com.ruoyi.system.domain.query.req.BillSettledReq;
import com.ruoyi.system.domain.query.req.IdsReq;
import com.ruoyi.system.domain.vo.BillGroupVo;
import com.ruoyi.system.domain.vo.DeliverMerchantSummaryVo;
import com.ruoyi.system.domain.vo.MerchantMonthlyTicketOverviewVo;
import com.ruoyi.system.domain.vo.SlReceiptBillStatisticsVo;
import com.ruoyi.system.domain.vo.SlReceiptBillVo;
import com.ruoyi.system.domain.vo.TicketReminderDashboardVo;
import org.apache.ibatis.annotations.Param;
import org.apache.poi.ss.formula.functions.T;

/**
 * 收据单Service接口
 * 
 * @author axiang
 * @date 2026-01-11
 */
public interface ISlReceiptBillService 
{
    /**
     * 查询收据单
     * 
     * @param id 收据单主键
     * @return 收据单
     */
    public SlReceiptBill selectSlReceiptBillById(Long id);

    /**
     * 查询收据单列表
     *
     * @return 收据单集合
     */
    public List<SlReceiptBill> selectSlReceiptBillList(SlReceiptBill slReceiptBill);

    /**
     * 新增收据单
     * 
     * @param slReceiptBill 收据单
     * @return 结果
     */
    public int insertSlReceiptBill(SlReceiptBill slReceiptBill);

    /**
     * 批量新增收据单
     *
     * @param slReceiptBills 收据单列表
     * @return 结果
     */
    public int insertSlReceiptBills(List<SlReceiptBill> slReceiptBills);

    /**
     * 修改收据单
     * 
     * @param slReceiptBill 收据单
     * @return 结果
     */
    public int updateSlReceiptBill(SlReceiptBill slReceiptBill);

    /**
     * 批量删除收据单
     * 
     * @param ids 需要删除的收据单主键集合
     * @return 结果
     */
    public int deleteSlReceiptBillByIds(Long[] ids);

    /**
     * 删除收据单信息
     * 
     * @param id 收据单主键
     * @return 结果
     */
    public int deleteSlReceiptBillById(Long id);

    TableDataInfo<SlReceiptBillVo> pageList(BillPageQuery query);

    SlReceiptBillStatisticsVo statisticsAmountAndCount(@Param("params") BillPageQuery query);

    AjaxResult batchDeliver(IdsReq req);

    AjaxResult cancelDeliver(IdsReq req);

    AjaxResult cancelDeliverRecord(Long recordId);

    DeliverMerchantSummaryVo deliverMerchantSummary(BillRecordQuery query);

    TableDataInfo deliverList(BillRecordQuery query);

    List<BillGroupVo> deliverGroup(Long recordId);

    void batchSettle(BillSettledReq req);

    AjaxResult quickPay(IdsReq req);

    AjaxResult cancelPay(IdsReq req);

    AjaxResult partialPay(IdsReq req);

    AjaxResult updateRemark(IdsReq req);

    MerchantMonthlyTicketOverviewVo merchantMonthlyOverview(String customerName, String regionCode,
                                                            String monthRange, String statusFilter,
                                                            boolean onlyUnsettled);

    void exportMerchantMonthlyOverview(String customerName, String regionCode,
                                       String monthRange, String statusFilter,
                                       boolean onlyUnsettled, OutputStream outputStream) throws IOException;

    TicketReminderDashboardVo ticketReminders();
}
