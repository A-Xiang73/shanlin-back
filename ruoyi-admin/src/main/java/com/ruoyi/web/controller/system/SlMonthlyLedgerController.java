package com.ruoyi.web.controller.system;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import javax.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.SlMonthlyLedger;
import com.ruoyi.system.service.ISlMonthlyLedgerService;

/**
 * 月度经营账本 Controller（汇总明细 + 每日汇总 + 导入导出）
 */
@RestController
@RequestMapping("/system/ledger")
public class SlMonthlyLedgerController extends BaseController {

    @Autowired
    private ISlMonthlyLedgerService monthlyLedgerService;

    /**
     * 查询月度账本明细列表与动态总汇总
     */
    @PreAuthorize("@ss.hasPermi('system:ledger:list')")
    @GetMapping("/list")
    public AjaxResult list(
            @RequestParam(value = "ledgerBook", required = false, defaultValue = "宜宾") String ledgerBook,
            @RequestParam(value = "ledgerMonth", required = false) String ledgerMonth,
            @RequestParam(value = "startDate", required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(value = "endDate", required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate,
            @RequestParam(value = "entryTypes", required = false) List<String> entryTypes,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "allMonths", required = false, defaultValue = "false") boolean allMonths) {
        return success(monthlyLedgerService.queryLedgerList(ledgerBook, ledgerMonth, startDate, endDate, entryTypes, keyword, allMonths));
    }

    /**
     * 查询每日汇总（17 列日历报表 + 顶部最新两日快照 + 期初核对）
     */
    @PreAuthorize("@ss.hasPermi('system:ledger:list')")
    @GetMapping("/daily")
    public AjaxResult daily(
            @RequestParam(value = "ledgerBook", required = false, defaultValue = "宜宾") String ledgerBook,
            @RequestParam(value = "ledgerMonth", required = false) String ledgerMonth) {
        return success(monthlyLedgerService.queryDailySummary(ledgerBook, ledgerMonth));
    }

    /**
     * 新增单条账本流水
     */
    @PreAuthorize("@ss.hasPermi('system:ledger:add')")
    @Log(title = "月度经营账本", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody SlMonthlyLedger ledger) {
        return success(monthlyLedgerService.insertLedger(ledger));
    }

    /**
     * 批量新增账本流水
     */
    @PreAuthorize("@ss.hasPermi('system:ledger:add')")
    @Log(title = "月度经营账本批量新增", businessType = BusinessType.INSERT)
    @PostMapping("/batch")
    public AjaxResult batchAdd(@RequestBody List<SlMonthlyLedger> ledgers) {
        return toAjax(monthlyLedgerService.insertLedgerBatch(ledgers));
    }

    /**
     * 修改账本流水
     */
    @PreAuthorize("@ss.hasPermi('system:ledger:edit')")
    @Log(title = "月度经营账本", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody SlMonthlyLedger ledger) {
        return success(monthlyLedgerService.updateLedger(ledger));
    }

    /**
     * 删除账本流水
     */
    @PreAuthorize("@ss.hasPermi('system:ledger:remove')")
    @Log(title = "月度经营账本", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(monthlyLedgerService.deleteLedgerByIds(ids));
    }

    /**
     * 设置或更新当月期初余额行
     */
    @PreAuthorize("@ss.hasPermi('system:ledger:edit')")
    @Log(title = "月度账本期初设置", businessType = BusinessType.UPDATE)
    @PostMapping("/opening")
    public AjaxResult saveOpening(@RequestBody SlMonthlyLedger opening) {
        return success(monthlyLedgerService.saveOpeningRow(opening));
    }

    /**
     * 一键结转上月期末余额为本月期初
     */
    @PreAuthorize("@ss.hasPermi('system:ledger:add')")
    @Log(title = "月度账本结转期初", businessType = BusinessType.INSERT)
    @PostMapping("/carryOver")
    public AjaxResult carryOver(
            @RequestParam(value = "ledgerBook", required = false, defaultValue = "宜宾") String ledgerBook,
            @RequestParam(value = "ledgerMonth") String ledgerMonth) {
        return success(monthlyLedgerService.carryOverFromPrevMonth(ledgerBook, ledgerMonth));
    }

    /**
     * 导入 Excel（支持直接导入《宜宾2026年11月.xlsx》等《汇总》工作表）
     */
    @PreAuthorize("@ss.hasPermi('system:ledger:import')")
    @Log(title = "月度经营账本导入", businessType = BusinessType.IMPORT)
    @PostMapping("/import")
    public AjaxResult importExcel(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "ledgerBook", required = false, defaultValue = "宜宾") String ledgerBook,
            @RequestParam(value = "ledgerMonth", required = false) String ledgerMonth,
            @RequestParam(value = "overwriteMonth", required = false, defaultValue = "true") boolean overwriteMonth) throws IOException {
        if (file == null || file.isEmpty()) {
            return error("请选择要导入的 Excel 文件");
        }
        Map<String, Object> result = monthlyLedgerService.importFromExcel(
                file.getInputStream(), ledgerBook, ledgerMonth, overwriteMonth);
        return success(result);
    }

    /**
     * 导出包含《汇总》与《每日汇总》双 Sheet 的 Excel
     */
    @PreAuthorize("@ss.hasPermi('system:ledger:export')")
    @Log(title = "月度经营账本导出", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void exportExcel(
            HttpServletResponse response,
            @RequestParam(value = "ledgerBook", required = false, defaultValue = "宜宾") String ledgerBook,
            @RequestParam(value = "ledgerMonth", required = false) String ledgerMonth) throws IOException {
        String filename = (ledgerBook == null ? "宜宾" : ledgerBook) + "_" + (ledgerMonth == null ? "" : ledgerMonth) + "_经营账本.xlsx";
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        response.setHeader("Content-Disposition", "attachment;filename=" + URLEncoder.encode(filename, StandardCharsets.UTF_8.name()));
        monthlyLedgerService.exportToExcel(ledgerBook, ledgerMonth, response.getOutputStream());
    }
}
