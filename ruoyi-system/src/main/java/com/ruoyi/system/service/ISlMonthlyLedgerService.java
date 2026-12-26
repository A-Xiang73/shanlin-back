package com.ruoyi.system.service;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import com.ruoyi.system.domain.SlMonthlyLedger;
import com.ruoyi.system.domain.vo.MonthlyLedgerDailyVo;
import com.ruoyi.system.domain.vo.MonthlyLedgerListVo;

/**
 * 月度经营总账 Service
 */
public interface ISlMonthlyLedgerService {

    MonthlyLedgerListVo queryLedgerList(String ledgerBook, String ledgerMonth, LocalDate startDate,
                                        LocalDate endDate, List<String> entryTypes, String keyword,
                                        boolean allMonths);

    MonthlyLedgerDailyVo queryDailySummary(String ledgerBook, String ledgerMonth);

    SlMonthlyLedger insertLedger(SlMonthlyLedger ledger);

    int insertLedgerBatch(List<SlMonthlyLedger> ledgers);

    SlMonthlyLedger updateLedger(SlMonthlyLedger ledger);

    int deleteLedgerByIds(Long[] ids);

    /** 一键将上月期末结余结转为本月期初行 */
    SlMonthlyLedger carryOverFromPrevMonth(String ledgerBook, String ledgerMonth);

    /** 保存/更新本月期初行 */
    SlMonthlyLedger saveOpeningRow(SlMonthlyLedger opening);

    /** 导入 Excel（支持直接导入《宜宾2026年11月.xlsx》的《汇总》页） */
    Map<String, Object> importFromExcel(InputStream inputStream, String ledgerBook,
                                        String targetMonth, boolean overwriteMonth) throws IOException;

    /** 导出包含《汇总》与《每日汇总》双 Sheet 的 Excel */
    void exportToExcel(String ledgerBook, String ledgerMonth, OutputStream outputStream) throws IOException;
}
