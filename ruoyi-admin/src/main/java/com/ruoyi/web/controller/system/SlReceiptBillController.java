package com.ruoyi.web.controller.system;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import javax.servlet.http.HttpServletResponse;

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
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.SlReceiptBill;
import com.ruoyi.system.service.ISlReceiptBillService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 收据单Controller
 *
 * @author axiang
 * @date 2026-01-11
 */
@RestController
@RequestMapping("/system/bill")
public class SlReceiptBillController extends BaseController {
    @Autowired
    private ISlReceiptBillService slReceiptBillService;

    /**
     * 查询收据单列表
     */
    @PreAuthorize("@ss.hasPermi('system:bill:list')")
    @PostMapping("/list")
    public TableDataInfo list(@RequestBody BillPageQuery query) {

        return slReceiptBillService.pageList(query);
    }

    /**
     * 导出收据单列表
     */
    @PreAuthorize("@ss.hasPermi('system:bill:export')")
    @Log(title = "收据单", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, BillPageQuery query) {
        query.setPageSize(9999);
        TableDataInfo<SlReceiptBillVo> dataInfo = slReceiptBillService.pageList(query);
        List<SlReceiptBillVo> rows = dataInfo.getRows();
        ExcelUtil<SlReceiptBillVo> util = new ExcelUtil<SlReceiptBillVo>(SlReceiptBillVo.class);
        util.exportExcel(response, rows, "收据单数据");
    }

    /**
     * 获取收据单详细信息
     */
    @PreAuthorize("@ss.hasPermi('system:bill:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id) {
        return success(slReceiptBillService.selectSlReceiptBillById(id));
    }

    /**
     * 新增收据单
     */
    @PreAuthorize("@ss.hasPermi('system:bill:add')")
    @Log(title = "收据单", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody SlReceiptBill slReceiptBill) {
        return toAjax(slReceiptBillService.insertSlReceiptBill(slReceiptBill));
    }

    /**
     * 批量新增收据单
     */
    @PreAuthorize("@ss.hasPermi('system:bill:add')")
    @Log(title = "收据单批量登记", businessType = BusinessType.INSERT)
    @PostMapping("/batch")
    public AjaxResult batchAdd(@RequestBody List<SlReceiptBill> slReceiptBills) {
        return toAjax(slReceiptBillService.insertSlReceiptBills(slReceiptBills));
    }

    /**
     * 修改收据单
     */
    @PreAuthorize("@ss.hasPermi('system:bill:edit')")
    @Log(title = "收据单", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody SlReceiptBill slReceiptBill) {
        return toAjax(slReceiptBillService.updateSlReceiptBill(slReceiptBill));
    }

    /**
     * 删除收据单
     */
    @PreAuthorize("@ss.hasPermi('system:bill:remove')")
    @Log(title = "收据单", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(slReceiptBillService.deleteSlReceiptBillByIds(ids));
    }

    /**
     * 统计单据数据
     */
    @PreAuthorize("@ss.hasPermi('system:bill:statistics')")
    @PostMapping("/statistics")
    public AjaxResult statistics(@RequestBody BillPageQuery query) {
        SlReceiptBillStatisticsVo vo = slReceiptBillService.statisticsAmountAndCount(query);
        return success(vo);
    }

    /**
     * 批量交票功能
     */
    @PreAuthorize("@ss.hasPermi('system:bill:batchDeliver')")
    @PostMapping("/batchDeliver")
    public AjaxResult batchDeliver(@RequestBody IdsReq req) {
        return slReceiptBillService.batchDeliver(req);
    }

    /**
     * 取消交票功能（支持单笔或批量取消未结算的已交票票据，并同步更新交票记录）
     */
    @PreAuthorize("@ss.hasPermi('system:bill:edit')")
    @Log(title = "取消交票", businessType = BusinessType.UPDATE)
    @PostMapping("/cancelDeliver")
    public AjaxResult cancelDeliver(@RequestBody IdsReq req) {
        return slReceiptBillService.cancelDeliver(req);
    }

    /**
     * 取消整条交票批次记录（仅恢复未结算票据）
     */
    @PreAuthorize("@ss.hasPermi('system:bill:edit')")
    @Log(title = "取消交票批次", businessType = BusinessType.UPDATE)
    @PostMapping("/cancelDeliverRecord/{recordId}")
    public AjaxResult cancelDeliverRecord(@PathVariable Long recordId) {
        return slReceiptBillService.cancelDeliverRecord(recordId);
    }

    /**
     * 交票记录按商家维度汇总
     */
    @PreAuthorize("@ss.hasPermi('system:bill:deliver:list')")
    @PostMapping("/deliverMerchantSummary")
    public AjaxResult deliverMerchantSummary(@RequestBody(required = false) BillRecordQuery query) {
        DeliverMerchantSummaryVo vo = slReceiptBillService.deliverMerchantSummary(query);
        return success(vo);
    }

    /**
     * 批量结算功能
     */
    @PreAuthorize("@ss.hasPermi('system:bill:batchSettle')")
    @PostMapping("/batchSettle")
    public AjaxResult batchSettle(@RequestBody BillSettledReq req) {
        slReceiptBillService.batchSettle(req);
        return success();
    }

    /**
     * 交票记录列表
     */
    @PreAuthorize("@ss.hasPermi('system:bill:deliver:list')")
    @PostMapping("/deliverList")
    public TableDataInfo deliverList(@RequestBody BillRecordQuery query) {

        return slReceiptBillService.deliverList(query);
    }

    /**
     * 交票分组详情
     */
    @PreAuthorize("@ss.hasPermi('system:bill:deliver:group')")
    @GetMapping("/deliverGroup/{recordId}")
    public AjaxResult deliverGroup(@PathVariable Long recordId) {
        List<BillGroupVo> vos = slReceiptBillService.deliverGroup(recordId);
        return success(vos);
    }

    /**
     * 首页票据提醒。
     */
    @GetMapping("/reminders")
    public AjaxResult reminders() {
        TicketReminderDashboardVo vo = slReceiptBillService.ticketReminders();
        return success(vo);
    }

    /**
     * 商家月度票据总览（商家 × 月份横向矩阵看板）
     */
    @PreAuthorize("@ss.hasPermi('system:bill:list')")
    @GetMapping("/merchantMonthlyOverview")
    public AjaxResult merchantMonthlyOverview(
            @RequestParam(value = "customerName", required = false) String customerName,
            @RequestParam(value = "regionCode", required = false) String regionCode,
            @RequestParam(value = "monthRange", required = false, defaultValue = "all") String monthRange,
            @RequestParam(value = "statusFilter", required = false, defaultValue = "all") String statusFilter,
            @RequestParam(value = "onlyUnsettled", required = false, defaultValue = "false") boolean onlyUnsettled) {
        MerchantMonthlyTicketOverviewVo vo = slReceiptBillService.merchantMonthlyOverview(
                customerName, regionCode, monthRange, statusFilter, onlyUnsettled);
        return success(vo);
    }

    /**
     * 快捷确认已打款（支持在商家月度总览抽屉内直接标记打款并记录打款日期）
     */
    @PreAuthorize("@ss.hasPermi('system:bill:batchSettle')")
    @Log(title = "票据快捷打款结算", businessType = BusinessType.UPDATE)
    @PostMapping("/quickPay")
    public AjaxResult quickPay(@RequestBody IdsReq req) {
        return slReceiptBillService.quickPay(req);
    }

    /**
     * 取消确认已打款（将已打款票据恢复为已交票·待打款状态，并同步交票记录状态）
     */
    @PreAuthorize("@ss.hasPermi('system:bill:batchSettle')")
    @Log(title = "取消确认打款", businessType = BusinessType.UPDATE)
    @PostMapping("/cancelPay")
    public AjaxResult cancelPay(@RequestBody IdsReq req) {
        return slReceiptBillService.cancelPay(req);
    }

    /**
     * 部分打款登记（累加已打款金额，自动记录打款备注，达到总额自动结清）
     */
    @PreAuthorize("@ss.hasPermi('system:bill:batchSettle')")
    @Log(title = "票据部分打款", businessType = BusinessType.UPDATE)
    @PostMapping("/partialPay")
    public AjaxResult partialPay(@RequestBody IdsReq req) {
        return slReceiptBillService.partialPay(req);
    }

    /**
     * 更新票据备注记录
     */
    @PreAuthorize("@ss.hasPermi('system:bill:edit')")
    @Log(title = "更新票据备注", businessType = BusinessType.UPDATE)
    @PostMapping("/updateRemark")
    public AjaxResult updateRemark(@RequestBody IdsReq req) {
        return slReceiptBillService.updateRemark(req);
    }

    /**
     * 导出商家月度票据总览 Excel
     */
    @PreAuthorize("@ss.hasPermi('system:bill:export')")
    @Log(title = "商家月度票据总览", businessType = BusinessType.EXPORT)
    @PostMapping("/merchantMonthlyOverview/export")
    public void exportMerchantMonthlyOverview(
            HttpServletResponse response,
            @RequestParam(value = "customerName", required = false) String customerName,
            @RequestParam(value = "regionCode", required = false) String regionCode,
            @RequestParam(value = "monthRange", required = false, defaultValue = "all") String monthRange,
            @RequestParam(value = "statusFilter", required = false, defaultValue = "all") String statusFilter,
            @RequestParam(value = "onlyUnsettled", required = false, defaultValue = "false") boolean onlyUnsettled) throws IOException {
        String filename = "商家月度票据总览.xlsx";
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        response.setHeader("Content-Disposition", "attachment;filename=" + URLEncoder.encode(filename, StandardCharsets.UTF_8.name()));
        slReceiptBillService.exportMerchantMonthlyOverview(
                customerName, regionCode, monthRange, statusFilter, onlyUnsettled, response.getOutputStream());
    }
}
