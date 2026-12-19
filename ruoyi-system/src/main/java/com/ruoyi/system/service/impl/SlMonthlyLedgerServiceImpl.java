package com.ruoyi.system.service.impl;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import cn.hutool.core.util.IdUtil;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.domain.SlMonthlyLedger;
import com.ruoyi.system.domain.vo.MonthlyLedgerDailyVo;
import com.ruoyi.system.domain.vo.MonthlyLedgerListVo;
import com.ruoyi.system.mapper.SlMonthlyLedgerMapper;
import com.ruoyi.system.service.ISlMonthlyLedgerService;

/**
 * 月度经营总账 Service 实现
 */
@Service
public class SlMonthlyLedgerServiceImpl implements ISlMonthlyLedgerService {

    public static final String DEFAULT_BOOK = "宜宾";
    public static final String TYPE_OPENING = "OPENING";
    public static final String TYPE_SALE = "SALE";
    public static final String TYPE_TICKET_CLEAR = "TICKET_CLEAR";
    public static final String TYPE_EXTRA_INCOME = "EXTRA_INCOME";
    public static final String TYPE_CASH_OUT = "CASH_OUT";
    public static final String TYPE_TRANSFER = "TRANSFER";
    public static final String TYPE_STOCK_IN = "STOCK_IN";
    public static final String TYPE_STOCK_ADJUST = "STOCK_ADJUST";

    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("yyyy-MM");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Autowired
    private SlMonthlyLedgerMapper ledgerMapper;

    @Override
    public MonthlyLedgerListVo queryLedgerList(String ledgerBook, String ledgerMonth, LocalDate startDate,
                                               LocalDate endDate, List<String> entryTypes, String keyword) {
        String book = normalizeBook(ledgerBook);
        String month = normalizeMonth(ledgerMonth);
        List<SlMonthlyLedger> rows = ledgerMapper.selectList(book, month, startDate, endDate, entryTypes, keyword);

        MonthlyLedgerListVo vo = new MonthlyLedgerListVo();
        vo.setLedgerBook(book);
        vo.setLedgerMonth(month);
        vo.setRows(rows);
        vo.setSubtotal(calculateSubtotal(rows));
        vo.setBooks(loadBookOptions(book));
        return vo;
    }

    @Override
    public MonthlyLedgerDailyVo queryDailySummary(String ledgerBook, String ledgerMonth) {
        String book = normalizeBook(ledgerBook);
        String month = normalizeMonth(ledgerMonth);
        YearMonth ym = YearMonth.parse(month, MONTH_FMT);

        List<SlMonthlyLedger> allRows = ledgerMapper.selectList(book, month, null, null, null, null);
        MonthlyLedgerDailyVo vo = buildDailySummary(book, ym, allRows);

        // 查询上月期末用于期初核对
        String prevMonth = ym.minusMonths(1).format(MONTH_FMT);
        MonthlyLedgerDailyVo.OpeningCheckVo check = vo.getOpeningCheck();
        check.setPrevMonth(prevMonth);
        List<SlMonthlyLedger> prevRows = ledgerMapper.selectList(book, prevMonth, null, null, null, null);
        if (prevRows != null && !prevRows.isEmpty()) {
            ClosingBalance prevClosing = computeClosingBalance(prevRows);
            check.setHasPrevMonthData(true);
            check.setPrevClosingCash(prevClosing.cash);
            check.setPrevClosingWechat(prevClosing.wechat);
            check.setPrevClosingMoney(prevClosing.money);
            check.setPrevClosingTicket(prevClosing.ticket);
            check.setPrevClosingTicketAmount(prevClosing.ticketAmount);
            check.setPrevClosingStock(prevClosing.stock);

            boolean matched = check.isHasOpeningRow()
                    && check.getOpeningTicket().equals(prevClosing.ticket)
                    && check.getOpeningTicketAmount().compareTo(prevClosing.ticketAmount) == 0
                    && check.getOpeningMoney().compareTo(prevClosing.money) == 0
                    && check.getOpeningStock().compareTo(prevClosing.stock) == 0;
            check.setMatchedPrevMonth(matched);
        } else {
            check.setHasPrevMonthData(false);
            check.setMatchedPrevMonth(true);
        }
        return vo;
    }

    @Override
    public SlMonthlyLedger insertLedger(SlMonthlyLedger ledger) {
        prepareLedgerForSave(ledger, true);
        ledgerMapper.insert(ledger);
        return ledger;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int insertLedgerBatch(List<SlMonthlyLedger> ledgers) {
        if (ledgers == null || ledgers.isEmpty()) {
            return 0;
        }
        int seq = 1;
        for (SlMonthlyLedger item : ledgers) {
            if (item.getSortOrder() == null || item.getSortOrder() == 0) {
                item.setSortOrder(seq++);
            }
            prepareLedgerForSave(item, true);
        }
        return ledgerMapper.insertBatch(ledgers);
    }

    @Override
    public SlMonthlyLedger updateLedger(SlMonthlyLedger ledger) {
        if (ledger == null || ledger.getId() == null) {
            throw new ServiceException("记录ID不能为空");
        }
        SlMonthlyLedger existing = ledgerMapper.selectById(ledger.getId());
        if (existing == null) {
            throw new ServiceException("该账本记录不存在或已被删除");
        }
        if (StringUtils.isBlank(ledger.getLedgerBook())) {
            ledger.setLedgerBook(existing.getLedgerBook());
        }
        if (ledger.getBizDate() == null) {
            ledger.setBizDate(existing.getBizDate());
        }
        if (StringUtils.isBlank(ledger.getEntryType())) {
            ledger.setEntryType(existing.getEntryType());
        }
        if (ledger.getSortOrder() == null) {
            ledger.setSortOrder(existing.getSortOrder());
        }
        prepareLedgerForSave(ledger, false);
        ledgerMapper.update(ledger);
        return ledger;
    }

    @Override
    public int deleteLedgerByIds(Long[] ids) {
        if (ids == null || ids.length == 0) {
            return 0;
        }
        return ledgerMapper.deleteByIds(ids);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SlMonthlyLedger carryOverFromPrevMonth(String ledgerBook, String ledgerMonth) {
        String book = normalizeBook(ledgerBook);
        String month = normalizeMonth(ledgerMonth);
        YearMonth ym = YearMonth.parse(month, MONTH_FMT);
        String prevMonth = ym.minusMonths(1).format(MONTH_FMT);

        List<SlMonthlyLedger> prevRows = ledgerMapper.selectList(book, prevMonth, null, null, null, null);
        if (prevRows == null || prevRows.isEmpty()) {
            throw new ServiceException("上月（" + prevMonth + "）暂无账本数据，无法自动结转，请手动设置期初值");
        }
        ClosingBalance closing = computeClosingBalance(prevRows);

        SlMonthlyLedger opening = new SlMonthlyLedger();
        opening.setLedgerBook(book);
        opening.setLedgerMonth(month);
        opening.setBizDate(ym.atDay(1));
        opening.setEntryType(TYPE_OPENING);
        opening.setSubjectName("初始值");
        opening.setCashAmount(closing.cash);
        opening.setWechatAmount(closing.wechat);
        opening.setTicketCount(closing.ticket);
        opening.setTicketAmount(closing.ticketAmount);
        opening.setStockChange(closing.stock);
        opening.setRemark("由 " + prevMonth + " 月末余额自动结转");
        opening.setSourceType("CARRY_OVER");
        opening.setSortOrder(0);
        return saveOpeningRow(opening);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SlMonthlyLedger saveOpeningRow(SlMonthlyLedger opening) {
        String book = normalizeBook(opening.getLedgerBook());
        String month = normalizeMonth(opening.getLedgerMonth());
        YearMonth ym = YearMonth.parse(month, MONTH_FMT);

        ledgerMapper.deleteOpeningByBookAndMonth(book, month);

        opening.setLedgerBook(book);
        opening.setLedgerMonth(month);
        opening.setBizDate(ym.atDay(1));
        opening.setEntryType(TYPE_OPENING);
        if (StringUtils.isBlank(opening.getSubjectName())) {
            opening.setSubjectName("初始值");
        }
        opening.setSortOrder(0);
        prepareLedgerForSave(opening, true);
        ledgerMapper.insert(opening);
        return opening;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> importFromExcel(InputStream inputStream, String ledgerBook,
                                               String targetMonth, boolean overwriteMonth) throws IOException {
        String book = normalizeBook(ledgerBook);
        List<SlMonthlyLedger> parsedRows = new ArrayList<>();

        try (Workbook workbook = WorkbookFactory.create(inputStream)) {
            Sheet sheet = workbook.getSheet("汇总");
            if (sheet == null) {
                sheet = workbook.getSheetAt(0);
            }
            if (sheet == null) {
                throw new ServiceException("Excel 文件中没有可读取的工作表");
            }

            Row headerRow = sheet.getRow(0);
            if (headerRow == null) {
                throw new ServiceException("Excel 缺少表头行（第 1 行）");
            }
            Map<String, Integer> colMap = buildHeaderColumnMap(headerRow);
            if (!colMap.containsKey("日期") || !colMap.containsKey("姓名")) {
                throw new ServiceException("未识别到《汇总》表头（需包含“日期”“姓名”列），请确认上传文件是否正确");
            }

            LocalDate lastValidDate = null;
            int sortOrder = 1;
            int lastRowNum = sheet.getLastRowNum();
            for (int r = 1; r <= lastRowNum; r++) {
                Row row = sheet.getRow(r);
                if (row == null) {
                    continue;
                }
                String firstCellText = readString(row.getCell(colMap.get("日期")));
                if ("总汇总".equals(firstCellText) || "快照日期".equals(firstCellText)) {
                    break;
                }

                String subjectName = readString(row.getCell(colMap.get("姓名")));
                LocalDate bizDate = readLocalDate(row.getCell(colMap.get("日期")));

                BigDecimal cash = readDecimal(getCell(row, colMap, "现金"));
                BigDecimal wechat = readDecimal(getCell(row, colMap, "微信"));
                BigDecimal rawCashWechat = readDecimal(getCell(row, colMap, "现金+微信"));
                int ticketCount = readInteger(getCell(row, colMap, "票"));
                BigDecimal ticketAmount = readDecimal(getCell(row, colMap, "票钱"));
                BigDecimal outWeight = readDecimal(getCell(row, colMap, "出库"));
                BigDecimal inWeight = readDecimal(getCell(row, colMap, "入库"));
                BigDecimal soldWeight = readDecimal(getCell(row, colMap, "卖出"));
                BigDecimal rawError = readDecimal(getCell(row, colMap, "误差"));
                BigDecimal rawStock = readDecimal(getCell(row, colMap, "库存"));
                BigDecimal damagedSold = readDecimal(getCell(row, colMap, "损蛋卖出"));
                BigDecimal noComm = readDecimal(getCell(row, colMap, "不计入提成好蛋"));
                int purchaseBoxes = readInteger(getCell(row, colMap, "进货数量"));
                String remark = readString(getCell(row, colMap, "备注"));

                boolean isBlankRow = bizDate == null && StringUtils.isBlank(subjectName)
                        && isZero(cash) && isZero(wechat) && ticketCount == 0 && isZero(ticketAmount)
                        && isZero(outWeight) && isZero(inWeight) && isZero(soldWeight) && isZero(rawStock);
                if (isBlankRow) {
                    continue;
                }
                if (bizDate == null) {
                    if (lastValidDate != null) {
                        bizDate = lastValidDate;
                    } else {
                        continue;
                    }
                } else {
                    lastValidDate = bizDate;
                }
                if (StringUtils.isBlank(subjectName)) {
                    subjectName = "未命名流水";
                }

                SlMonthlyLedger item = new SlMonthlyLedger();
                item.setLedgerBook(book);
                item.setBizDate(bizDate);
                item.setLedgerMonth(bizDate.format(MONTH_FMT));
                item.setSubjectName(subjectName.trim());
                item.setCashAmount(cash);
                item.setWechatAmount(wechat);
                BigDecimal computedTotal = cash.add(wechat);
                item.setCashWechatTotal(isZero(computedTotal) && !isZero(rawCashWechat) ? rawCashWechat : computedTotal);
                item.setTicketCount(ticketCount);
                item.setTicketAmount(ticketAmount);
                item.setOutWeight(outWeight);
                item.setInWeight(inWeight);
                item.setSoldWeight(soldWeight);
                item.setDamagedSoldWeight(damagedSold);
                item.setNoCommissionWeight(noComm);
                item.setPurchaseBoxes(purchaseBoxes);
                item.setRemark(remark);
                item.setSourceType("EXCEL");

                String entryType = inferEntryType(item.getSubjectName(), item.getCashAmount(), item.getWechatAmount(),
                        item.getCashWechatTotal(), ticketCount, ticketAmount, outWeight, inWeight, soldWeight, rawStock);
                item.setEntryType(entryType);

                if (TYPE_OPENING.equals(entryType)) {
                    item.setWeightError(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
                    item.setStockChange(rawStock);
                    item.setSortOrder(0);
                } else if (TYPE_SALE.equals(entryType)) {
                    // 正常员工销售自动按 出库-入库-卖出 计算误差；若为负卖出冲正等特殊行保留原值
                    if (!isZero(outWeight) || !isZero(inWeight) || !isZero(soldWeight)) {
                        if (soldWeight.compareTo(BigDecimal.ZERO) < 0 && isZero(rawError)) {
                            item.setWeightError(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
                        } else {
                            item.setWeightError(outWeight.subtract(inWeight).subtract(soldWeight).setScale(2, RoundingMode.HALF_UP));
                        }
                        item.setStockChange(inWeight.subtract(outWeight).setScale(2, RoundingMode.HALF_UP));
                    } else {
                        item.setWeightError(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
                        item.setStockChange(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
                    }
                    item.setSortOrder(sortOrder++);
                } else {
                    item.setWeightError(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
                    item.setStockChange(rawStock);
                    item.setSortOrder(sortOrder++);
                }

                item.setId(IdUtil.getSnowflake().nextId());
                String operator = safeUsername();
                Date now = DateUtils.getNowDate();
                item.setCreateBy(operator);
                item.setCreateTime(now);
                item.setUpdateBy(operator);
                item.setUpdateTime(now);
                parsedRows.add(item);
            }
        }

        if (parsedRows.isEmpty()) {
            throw new ServiceException("未在 Excel《汇总》页解析到有效业务数据");
        }

        // 以 Excel 内最主要月份作为导入月份（允许跨月行时按文件内首条有效日期归档）
        String detectedMonth = StringUtils.isNotBlank(targetMonth)
                ? resolveImportMonth(parsedRows, targetMonth)
                : parsedRows.get(0).getLedgerMonth();

        for (SlMonthlyLedger row : parsedRows) {
            row.setLedgerMonth(detectedMonth);
        }

        if (overwriteMonth) {
            ledgerMapper.deleteByBookAndMonth(book, detectedMonth);
        }
        ledgerMapper.insertBatch(parsedRows);

        Map<String, Object> result = new HashMap<>();
        result.put("ledgerBook", book);
        result.put("ledgerMonth", detectedMonth);
        result.put("importedCount", parsedRows.size());
        return result;
    }

    @Override
    public void exportToExcel(String ledgerBook, String ledgerMonth, OutputStream outputStream) throws IOException {
        String book = normalizeBook(ledgerBook);
        String month = normalizeMonth(ledgerMonth);
        MonthlyLedgerListVo listVo = queryLedgerList(book, month, null, null, null, null);
        MonthlyLedgerDailyVo dailyVo = queryDailySummary(book, month);

        try (XSSFWorkbook wb = new XSSFWorkbook()) {
            CellStyle headerStyle = createHeaderStyle(wb);
            CellStyle textStyle = createDataStyle(wb, HorizontalAlignment.CENTER);
            CellStyle numStyle = createNumberStyle(wb);
            CellStyle totalStyle = createTotalStyle(wb);

            // ========== Sheet 1: 汇总 ==========
            Sheet s1 = wb.createSheet("汇总");
            String[] s1Headers = {
                    "日期", "类型", "姓名/摘要", "现金+微信", "现金", "微信",
                    "票", "票钱", "出库", "入库", "卖出", "误差",
                    "库存变动", "损蛋卖出", "不计入提成好蛋", "进货数量", "备注"
            };
            Row h1 = s1.createRow(0);
            h1.setHeightInPoints(24);
            for (int i = 0; i < s1Headers.length; i++) {
                Cell cell = h1.createCell(i);
                cell.setCellValue(s1Headers[i]);
                cell.setCellStyle(headerStyle);
                s1.setColumnWidth(i, (i == 2 || i == 16) ? 18 * 256 : 13 * 256);
            }

            List<SlMonthlyLedger> exportRows = new ArrayList<>(listVo.getRows());
            exportRows.sort((a, b) -> {
                int oa = TYPE_OPENING.equals(a.getEntryType()) ? 0 : 1;
                int ob = TYPE_OPENING.equals(b.getEntryType()) ? 0 : 1;
                if (oa != ob) return Integer.compare(oa, ob);
                if (a.getBizDate() != null && b.getBizDate() != null) {
                    int dc = a.getBizDate().compareTo(b.getBizDate());
                    if (dc != 0) return dc;
                }
                int sa = a.getSortOrder() == null ? 0 : a.getSortOrder();
                int sb = b.getSortOrder() == null ? 0 : b.getSortOrder();
                if (sa != sb) return Integer.compare(sa, sb);
                return Long.compare(a.getId() == null ? 0L : a.getId(), b.getId() == null ? 0L : b.getId());
            });

            int rIdx = 1;
            for (SlMonthlyLedger item : exportRows) {
                Row row = s1.createRow(rIdx++);
                setTextCell(row, 0, item.getBizDate() != null ? item.getBizDate().format(DATE_FMT) : "", textStyle);
                setTextCell(row, 1, entryTypeLabel(item.getEntryType()), textStyle);
                setTextCell(row, 2, item.getSubjectName(), textStyle);
                setNumCell(row, 3, item.getCashWechatTotal(), numStyle);
                setNumCell(row, 4, item.getCashAmount(), numStyle);
                setNumCell(row, 5, item.getWechatAmount(), numStyle);
                setIntCell(row, 6, item.getTicketCount(), numStyle);
                setNumCell(row, 7, item.getTicketAmount(), numStyle);
                setNumCell(row, 8, item.getOutWeight(), numStyle);
                setNumCell(row, 9, item.getInWeight(), numStyle);
                setNumCell(row, 10, item.getSoldWeight(), numStyle);
                setNumCell(row, 11, item.getWeightError(), numStyle);
                setNumCell(row, 12, item.getStockChange(), numStyle);
                setNumCell(row, 13, item.getDamagedSoldWeight(), numStyle);
                setNumCell(row, 14, item.getNoCommissionWeight(), numStyle);
                setIntCell(row, 15, item.getPurchaseBoxes(), numStyle);
                setTextCell(row, 16, item.getRemark(), textStyle);
            }

            MonthlyLedgerListVo.SubtotalVo sub = listVo.getSubtotal();
            Row totalRow1 = s1.createRow(rIdx);
            setTextCell(totalRow1, 0, "总汇总", totalStyle);
            setTextCell(totalRow1, 1, "", totalStyle);
            setTextCell(totalRow1, 2, "共 " + listVo.getRows().size() + " 条", totalStyle);
            setNumCell(totalRow1, 3, sub.getCashWechatTotal(), totalStyle);
            setNumCell(totalRow1, 4, sub.getCashAmount(), totalStyle);
            setNumCell(totalRow1, 5, sub.getWechatAmount(), totalStyle);
            setIntCell(totalRow1, 6, sub.getTicketCount(), totalStyle);
            setNumCell(totalRow1, 7, sub.getTicketAmount(), totalStyle);
            setNumCell(totalRow1, 8, sub.getOutWeight(), totalStyle);
            setNumCell(totalRow1, 9, sub.getInWeight(), totalStyle);
            setNumCell(totalRow1, 10, sub.getSoldWeight(), totalStyle);
            setNumCell(totalRow1, 11, sub.getWeightError(), totalStyle);
            setNumCell(totalRow1, 12, sub.getStockChange(), totalStyle);
            setNumCell(totalRow1, 13, sub.getDamagedSoldWeight(), totalStyle);
            setNumCell(totalRow1, 14, sub.getNoCommissionWeight(), totalStyle);
            setIntCell(totalRow1, 15, sub.getPurchaseBoxes(), totalStyle);
            setTextCell(totalRow1, 16, "", totalStyle);
            s1.createFreezePane(0, 1);

            // ========== Sheet 2: 每日汇总 ==========
            Sheet s2 = wb.createSheet("每日汇总");
            String[] s2Headers = {
                    "日期", "开票", "消票", "开票金额", "消票金额", "票余额", "票钱余额",
                    "业务收款", "额外收钱", "当日收现", "资金转出转入", "净现金流", "钱余额",
                    "卖出(斤)", "损蛋(斤)", "误差(斤)", "不计入提成好蛋(斤)", "库存余额(斤)"
            };
            Row h2 = s2.createRow(0);
            h2.setHeightInPoints(24);
            for (int i = 0; i < s2Headers.length; i++) {
                Cell cell = h2.createCell(i);
                cell.setCellValue(s2Headers[i]);
                cell.setCellStyle(headerStyle);
                s2.setColumnWidth(i, i == 0 ? 14 * 256 : 15 * 256);
            }

            int dIdx = 1;
            for (MonthlyLedgerDailyVo.DailyRowVo dr : dailyVo.getDailyRows()) {
                Row row = s2.createRow(dIdx++);
                setTextCell(row, 0, dr.getBizDate(), textStyle);
                if (!dr.isHasData()) {
                    for (int c = 1; c < s2Headers.length; c++) {
                        setTextCell(row, c, "", textStyle);
                    }
                    continue;
                }
                setIntCell(row, 1, dr.getIssueTicket(), numStyle);
                setIntCell(row, 2, dr.getClearTicket(), numStyle);
                setNumCell(row, 3, dr.getIssueTicketAmount(), numStyle);
                setNumCell(row, 4, dr.getClearTicketAmount(), numStyle);
                setIntCell(row, 5, dr.getTicketBalance(), numStyle);
                setNumCell(row, 6, dr.getTicketAmountBalance(), numStyle);
                setNumCell(row, 7, dr.getBusinessReceive(), numStyle);
                setNumCell(row, 8, dr.getExtraReceive(), numStyle);
                setNumCell(row, 9, dr.getDailyReceive(), numStyle);
                setNumCell(row, 10, dr.getCashTransfer(), numStyle);
                setNumCell(row, 11, dr.getNetCashFlow(), numStyle);
                setNumCell(row, 12, dr.getMoneyBalance(), numStyle);
                setNumCell(row, 13, dr.getSoldWeight(), numStyle);
                setNumCell(row, 14, dr.getDamagedSoldWeight(), numStyle);
                setNumCell(row, 15, dr.getWeightError(), numStyle);
                setNumCell(row, 16, dr.getNoCommissionWeight(), numStyle);
                setNumCell(row, 17, dr.getStockBalance(), numStyle);
            }

            MonthlyLedgerDailyVo.DailyRowVo mt = dailyVo.getMonthTotal();
            Row totalRow2 = s2.createRow(dIdx);
            setTextCell(totalRow2, 0, "当月合计/期末", totalStyle);
            setIntCell(totalRow2, 1, mt.getIssueTicket(), totalStyle);
            setIntCell(totalRow2, 2, mt.getClearTicket(), totalStyle);
            setNumCell(totalRow2, 3, mt.getIssueTicketAmount(), totalStyle);
            setNumCell(totalRow2, 4, mt.getClearTicketAmount(), totalStyle);
            setIntCell(totalRow2, 5, mt.getTicketBalance(), totalStyle);
            setNumCell(totalRow2, 6, mt.getTicketAmountBalance(), totalStyle);
            setNumCell(totalRow2, 7, mt.getBusinessReceive(), totalStyle);
            setNumCell(totalRow2, 8, mt.getExtraReceive(), totalStyle);
            setNumCell(totalRow2, 9, mt.getDailyReceive(), totalStyle);
            setNumCell(totalRow2, 10, mt.getCashTransfer(), totalStyle);
            setNumCell(totalRow2, 11, mt.getNetCashFlow(), totalStyle);
            setNumCell(totalRow2, 12, mt.getMoneyBalance(), totalStyle);
            setNumCell(totalRow2, 13, mt.getSoldWeight(), totalStyle);
            setNumCell(totalRow2, 14, mt.getDamagedSoldWeight(), totalStyle);
            setNumCell(totalRow2, 15, mt.getWeightError(), totalStyle);
            setNumCell(totalRow2, 16, mt.getNoCommissionWeight(), totalStyle);
            setNumCell(totalRow2, 17, mt.getStockBalance(), totalStyle);
            s2.createFreezePane(0, 1);

            wb.write(outputStream);
            outputStream.flush();
        }
    }

    // ==================== 核心计算与辅助方法 ====================

    private void prepareLedgerForSave(SlMonthlyLedger ledger, boolean isNew) {
        if (ledger == null) {
            throw new ServiceException("账本数据不能为空");
        }
        String book = normalizeBook(ledger.getLedgerBook());
        if (ledger.getBizDate() == null) {
            throw new ServiceException("业务日期不能为空");
        }
        if (StringUtils.isBlank(ledger.getSubjectName())) {
            throw new ServiceException("名称/摘要不能为空");
        }

        String month = StringUtils.isNotBlank(ledger.getLedgerMonth())
                ? ledger.getLedgerMonth().trim()
                : ledger.getBizDate().format(MONTH_FMT);
        String entryType = StringUtils.isNotBlank(ledger.getEntryType())
                ? ledger.getEntryType().trim()
                : TYPE_SALE;

        BigDecimal cash = safeDec(ledger.getCashAmount());
        BigDecimal wechat = safeDec(ledger.getWechatAmount());
        int ticketCount = ledger.getTicketCount() == null ? 0 : ledger.getTicketCount();
        BigDecimal ticketAmount = safeDec(ledger.getTicketAmount());
        BigDecimal outWeight = safeDec(ledger.getOutWeight());
        BigDecimal inWeight = safeDec(ledger.getInWeight());
        BigDecimal soldWeight = safeDec(ledger.getSoldWeight());
        BigDecimal stockChange = safeDec(ledger.getStockChange());
        BigDecimal damagedSold = safeDec(ledger.getDamagedSoldWeight());
        BigDecimal noComm = safeDec(ledger.getNoCommissionWeight());
        int purchaseBoxes = ledger.getPurchaseBoxes() == null ? 0 : ledger.getPurchaseBoxes();

        // 按业务类型防呆规整符号
        if (TYPE_TICKET_CLEAR.equals(entryType)) {
            if (ticketCount > 0) {
                ticketCount = -ticketCount;
            }
            if (ticketAmount.compareTo(BigDecimal.ZERO) > 0) {
                ticketAmount = ticketAmount.negate();
            }
        } else if (TYPE_CASH_OUT.equals(entryType)) {
            if (cash.compareTo(BigDecimal.ZERO) > 0) {
                cash = cash.negate();
            }
            if (wechat.compareTo(BigDecimal.ZERO) > 0) {
                wechat = wechat.negate();
            }
        }

        BigDecimal cashWechatTotal = cash.add(wechat).setScale(2, RoundingMode.HALF_UP);
        BigDecimal weightError = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        if (TYPE_SALE.equals(entryType)) {
            if (!isZero(outWeight) || !isZero(inWeight) || !isZero(soldWeight)) {
                weightError = outWeight.subtract(inWeight).subtract(soldWeight).setScale(2, RoundingMode.HALF_UP);
                stockChange = inWeight.subtract(outWeight).setScale(2, RoundingMode.HALF_UP);
            } else {
                stockChange = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            }
        } else if (TYPE_STOCK_IN.equals(entryType)) {
            if (isZero(stockChange) && !isZero(inWeight)) {
                stockChange = inWeight.abs();
            } else if (stockChange.compareTo(BigDecimal.ZERO) < 0) {
                stockChange = stockChange.abs();
            }
        }

        ledger.setLedgerBook(book);
        ledger.setLedgerMonth(month);
        ledger.setEntryType(entryType);
        ledger.setSubjectName(ledger.getSubjectName().trim());
        ledger.setCashAmount(cash);
        ledger.setWechatAmount(wechat);
        ledger.setCashWechatTotal(cashWechatTotal);
        ledger.setTicketCount(ticketCount);
        ledger.setTicketAmount(ticketAmount);
        ledger.setOutWeight(outWeight);
        ledger.setInWeight(inWeight);
        ledger.setSoldWeight(soldWeight);
        ledger.setWeightError(weightError);
        ledger.setStockChange(stockChange);
        ledger.setDamagedSoldWeight(damagedSold);
        ledger.setNoCommissionWeight(noComm);
        ledger.setPurchaseBoxes(purchaseBoxes);
        if (ledger.getSortOrder() == null) {
            ledger.setSortOrder(TYPE_OPENING.equals(entryType) ? 0 : 100);
        }
        if (StringUtils.isBlank(ledger.getSourceType())) {
            ledger.setSourceType("MANUAL");
        }

        String operator = safeUsername();
        Date now = DateUtils.getNowDate();
        if (isNew) {
            ledger.setId(IdUtil.getSnowflake().nextId());
            ledger.setCreateBy(operator);
            ledger.setCreateTime(now);
        }
        ledger.setUpdateBy(operator);
        ledger.setUpdateTime(now);
    }

    private MonthlyLedgerListVo.SubtotalVo calculateSubtotal(List<SlMonthlyLedger> rows) {
        MonthlyLedgerListVo.SubtotalVo sub = new MonthlyLedgerListVo.SubtotalVo();
        if (rows == null) {
            return sub;
        }
        for (SlMonthlyLedger r : rows) {
            sub.setCashWechatTotal(sub.getCashWechatTotal().add(safeDec(r.getCashWechatTotal())));
            sub.setCashAmount(sub.getCashAmount().add(safeDec(r.getCashAmount())));
            sub.setWechatAmount(sub.getWechatAmount().add(safeDec(r.getWechatAmount())));
            sub.setTicketCount(sub.getTicketCount() + (r.getTicketCount() == null ? 0 : r.getTicketCount()));
            sub.setTicketAmount(sub.getTicketAmount().add(safeDec(r.getTicketAmount())));
            sub.setOutWeight(sub.getOutWeight().add(safeDec(r.getOutWeight())));
            sub.setInWeight(sub.getInWeight().add(safeDec(r.getInWeight())));
            sub.setSoldWeight(sub.getSoldWeight().add(safeDec(r.getSoldWeight())));
            sub.setWeightError(sub.getWeightError().add(safeDec(r.getWeightError())));
            sub.setStockChange(sub.getStockChange().add(safeDec(r.getStockChange())));
            sub.setDamagedSoldWeight(sub.getDamagedSoldWeight().add(safeDec(r.getDamagedSoldWeight())));
            sub.setNoCommissionWeight(sub.getNoCommissionWeight().add(safeDec(r.getNoCommissionWeight())));
            sub.setPurchaseBoxes(sub.getPurchaseBoxes() + (r.getPurchaseBoxes() == null ? 0 : r.getPurchaseBoxes()));
        }
        return sub;
    }

    private MonthlyLedgerDailyVo buildDailySummary(String book, YearMonth ym, List<SlMonthlyLedger> allRows) {
        MonthlyLedgerDailyVo vo = new MonthlyLedgerDailyVo();
        vo.setLedgerBook(book);
        vo.setLedgerMonth(ym.format(MONTH_FMT));

        MonthlyLedgerDailyVo.OpeningCheckVo openingCheck = new MonthlyLedgerDailyVo.OpeningCheckVo();
        Map<LocalDate, List<SlMonthlyLedger>> byDate = new LinkedHashMap<>();

        BigDecimal openCash = BigDecimal.ZERO;
        BigDecimal openWechat = BigDecimal.ZERO;
        BigDecimal openMoney = BigDecimal.ZERO;
        int openTicket = 0;
        BigDecimal openTicketAmount = BigDecimal.ZERO;
        BigDecimal openStock = BigDecimal.ZERO;

        BigDecimal totalCash = BigDecimal.ZERO;
        BigDecimal totalWechat = BigDecimal.ZERO;

        if (allRows != null) {
            for (SlMonthlyLedger row : allRows) {
                totalCash = totalCash.add(safeDec(row.getCashAmount()));
                totalWechat = totalWechat.add(safeDec(row.getWechatAmount()));
                if (TYPE_OPENING.equals(row.getEntryType())) {
                    openingCheck.setHasOpeningRow(true);
                    openCash = openCash.add(safeDec(row.getCashAmount()));
                    openWechat = openWechat.add(safeDec(row.getWechatAmount()));
                    openMoney = openMoney.add(safeDec(row.getCashWechatTotal()));
                    openTicket += (row.getTicketCount() == null ? 0 : row.getTicketCount());
                    openTicketAmount = openTicketAmount.add(safeDec(row.getTicketAmount()));
                    openStock = openStock.add(safeDec(row.getStockChange()));
                } else if (row.getBizDate() != null) {
                    byDate.computeIfAbsent(row.getBizDate(), k -> new ArrayList<>()).add(row);
                }
            }
        }

        openingCheck.setOpeningCash(openCash.setScale(2, RoundingMode.HALF_UP));
        openingCheck.setOpeningWechat(openWechat.setScale(2, RoundingMode.HALF_UP));
        openingCheck.setOpeningMoney(openMoney.setScale(2, RoundingMode.HALF_UP));
        openingCheck.setOpeningTicket(openTicket);
        openingCheck.setOpeningTicketAmount(openTicketAmount.setScale(2, RoundingMode.HALF_UP));
        openingCheck.setOpeningStock(openStock.setScale(2, RoundingMode.HALF_UP));
        vo.setOpeningCheck(openingCheck);
        vo.setLatestCashBalance(totalCash.setScale(2, RoundingMode.HALF_UP));
        vo.setLatestWechatBalance(totalWechat.setScale(2, RoundingMode.HALF_UP));

        int runTicket = openTicket;
        BigDecimal runTicketAmount = openTicketAmount;
        BigDecimal runMoney = openMoney;
        BigDecimal runStock = openStock;

        MonthlyLedgerDailyVo.DailyRowVo monthTotal = new MonthlyLedgerDailyVo.DailyRowVo();
        monthTotal.setBizDate("当月合计");
        monthTotal.setHasData(allRows != null && !allRows.isEmpty());

        List<MonthlyLedgerDailyVo.DailyRowVo> dailyRows = new ArrayList<>();
        List<MonthlyLedgerDailyVo.DailyRowVo> dataDays = new ArrayList<>();

        int daysInMonth = ym.lengthOfMonth();
        for (int day = 1; day <= daysInMonth; day++) {
            LocalDate date = ym.atDay(day);
            List<SlMonthlyLedger> dayEntries = byDate.getOrDefault(date, Collections.emptyList());

            MonthlyLedgerDailyVo.DailyRowVo dr = new MonthlyLedgerDailyVo.DailyRowVo();
            dr.setBizDate(date.format(DATE_FMT));
            boolean hasDayRecord = !dayEntries.isEmpty() || (day == 1 && openingCheck.isHasOpeningRow());
            dr.setHasData(hasDayRecord);

            int issueTicket = 0;
            int clearTicket = 0;
            BigDecimal issueTicketAmt = BigDecimal.ZERO;
            BigDecimal clearTicketAmt = BigDecimal.ZERO;
            BigDecimal businessReceive = BigDecimal.ZERO;
            BigDecimal cashTransfer = BigDecimal.ZERO;
            BigDecimal netCashFlow = BigDecimal.ZERO;
            BigDecimal soldWeight = BigDecimal.ZERO;
            BigDecimal damagedSold = BigDecimal.ZERO;
            BigDecimal weightError = BigDecimal.ZERO;
            BigDecimal noComm = BigDecimal.ZERO;

            for (SlMonthlyLedger item : dayEntries) {
                int tc = item.getTicketCount() == null ? 0 : item.getTicketCount();
                BigDecimal ta = safeDec(item.getTicketAmount());
                BigDecimal cw = safeDec(item.getCashWechatTotal());
                BigDecimal ow = safeDec(item.getOutWeight());
                BigDecimal sc = safeDec(item.getStockChange());

                if (tc > 0) {
                    issueTicket += tc;
                    issueTicketAmt = issueTicketAmt.add(ta);
                } else if (tc < 0) {
                    clearTicket += (-tc);
                    clearTicketAmt = clearTicketAmt.add(ta.negate());
                }

                // 严格对齐原 Excel：出库>0 的员工销售计入业务收款
                if (ow.compareTo(BigDecimal.ZERO) > 0) {
                    businessReceive = businessReceive.add(cw);
                }
                if (cw.compareTo(BigDecimal.ZERO) < 0) {
                    cashTransfer = cashTransfer.add(cw);
                }
                netCashFlow = netCashFlow.add(cw);

                soldWeight = soldWeight.add(safeDec(item.getSoldWeight()));
                damagedSold = damagedSold.add(safeDec(item.getDamagedSoldWeight()));
                weightError = weightError.add(safeDec(item.getWeightError()));
                noComm = noComm.add(safeDec(item.getNoCommissionWeight()));

                runTicket += tc;
                runTicketAmount = runTicketAmount.add(ta);
                runMoney = runMoney.add(cw);
                runStock = runStock.add(sc);
            }

            BigDecimal dailyReceive = netCashFlow.subtract(cashTransfer);
            BigDecimal extraReceive = dailyReceive.subtract(businessReceive);

            dr.setIssueTicket(issueTicket);
            dr.setClearTicket(clearTicket);
            dr.setIssueTicketAmount(issueTicketAmt.setScale(2, RoundingMode.HALF_UP));
            dr.setClearTicketAmount(clearTicketAmt.setScale(2, RoundingMode.HALF_UP));
            dr.setTicketBalance(runTicket);
            dr.setTicketAmountBalance(runTicketAmount.setScale(2, RoundingMode.HALF_UP));
            dr.setBusinessReceive(businessReceive.setScale(2, RoundingMode.HALF_UP));
            dr.setExtraReceive(extraReceive.setScale(2, RoundingMode.HALF_UP));
            dr.setDailyReceive(dailyReceive.setScale(2, RoundingMode.HALF_UP));
            dr.setCashTransfer(cashTransfer.setScale(2, RoundingMode.HALF_UP));
            dr.setNetCashFlow(netCashFlow.setScale(2, RoundingMode.HALF_UP));
            dr.setMoneyBalance(runMoney.setScale(2, RoundingMode.HALF_UP));
            dr.setStockBalance(runStock.setScale(2, RoundingMode.HALF_UP));
            dr.setSoldWeight(soldWeight.setScale(2, RoundingMode.HALF_UP));
            dr.setDamagedSoldWeight(damagedSold.setScale(2, RoundingMode.HALF_UP));
            dr.setWeightError(weightError.setScale(2, RoundingMode.HALF_UP));
            dr.setNoCommissionWeight(noComm.setScale(2, RoundingMode.HALF_UP));

            dailyRows.add(dr);
            if (hasDayRecord) {
                dataDays.add(dr);
                monthTotal.setIssueTicket(monthTotal.getIssueTicket() + issueTicket);
                monthTotal.setClearTicket(monthTotal.getClearTicket() + clearTicket);
                monthTotal.setIssueTicketAmount(monthTotal.getIssueTicketAmount().add(issueTicketAmt));
                monthTotal.setClearTicketAmount(monthTotal.getClearTicketAmount().add(clearTicketAmt));
                monthTotal.setBusinessReceive(monthTotal.getBusinessReceive().add(businessReceive));
                monthTotal.setExtraReceive(monthTotal.getExtraReceive().add(extraReceive));
                monthTotal.setDailyReceive(monthTotal.getDailyReceive().add(dailyReceive));
                monthTotal.setCashTransfer(monthTotal.getCashTransfer().add(cashTransfer));
                monthTotal.setNetCashFlow(monthTotal.getNetCashFlow().add(netCashFlow));
                monthTotal.setSoldWeight(monthTotal.getSoldWeight().add(soldWeight));
                monthTotal.setDamagedSoldWeight(monthTotal.getDamagedSoldWeight().add(damagedSold));
                monthTotal.setWeightError(monthTotal.getWeightError().add(weightError));
                monthTotal.setNoCommissionWeight(monthTotal.getNoCommissionWeight().add(noComm));
            }
        }

        monthTotal.setIssueTicketAmount(monthTotal.getIssueTicketAmount().setScale(2, RoundingMode.HALF_UP));
        monthTotal.setClearTicketAmount(monthTotal.getClearTicketAmount().setScale(2, RoundingMode.HALF_UP));
        monthTotal.setTicketBalance(runTicket);
        monthTotal.setTicketAmountBalance(runTicketAmount.setScale(2, RoundingMode.HALF_UP));
        monthTotal.setBusinessReceive(monthTotal.getBusinessReceive().setScale(2, RoundingMode.HALF_UP));
        monthTotal.setExtraReceive(monthTotal.getExtraReceive().setScale(2, RoundingMode.HALF_UP));
        monthTotal.setDailyReceive(monthTotal.getDailyReceive().setScale(2, RoundingMode.HALF_UP));
        monthTotal.setCashTransfer(monthTotal.getCashTransfer().setScale(2, RoundingMode.HALF_UP));
        monthTotal.setNetCashFlow(monthTotal.getNetCashFlow().setScale(2, RoundingMode.HALF_UP));
        monthTotal.setMoneyBalance(runMoney.setScale(2, RoundingMode.HALF_UP));
        monthTotal.setStockBalance(runStock.setScale(2, RoundingMode.HALF_UP));
        monthTotal.setSoldWeight(monthTotal.getSoldWeight().setScale(2, RoundingMode.HALF_UP));
        monthTotal.setDamagedSoldWeight(monthTotal.getDamagedSoldWeight().setScale(2, RoundingMode.HALF_UP));
        monthTotal.setWeightError(monthTotal.getWeightError().setScale(2, RoundingMode.HALF_UP));
        monthTotal.setNoCommissionWeight(monthTotal.getNoCommissionWeight().setScale(2, RoundingMode.HALF_UP));

        // 最新两日快照（最新在前）
        List<MonthlyLedgerDailyVo.DailyRowVo> snapshots = new ArrayList<>();
        if (!dataDays.isEmpty()) {
            snapshots.add(dataDays.get(dataDays.size() - 1));
            if (dataDays.size() >= 2) {
                snapshots.add(dataDays.get(dataDays.size() - 2));
            }
        }

        vo.setDailyRows(dailyRows);
        vo.setSnapshots(snapshots);
        vo.setMonthTotal(monthTotal);
        return vo;
    }

    private static class ClosingBalance {
        BigDecimal cash = BigDecimal.ZERO;
        BigDecimal wechat = BigDecimal.ZERO;
        BigDecimal money = BigDecimal.ZERO;
        int ticket = 0;
        BigDecimal ticketAmount = BigDecimal.ZERO;
        BigDecimal stock = BigDecimal.ZERO;
    }

    private ClosingBalance computeClosingBalance(List<SlMonthlyLedger> rows) {
        ClosingBalance cb = new ClosingBalance();
        for (SlMonthlyLedger r : rows) {
            cb.cash = cb.cash.add(safeDec(r.getCashAmount()));
            cb.wechat = cb.wechat.add(safeDec(r.getWechatAmount()));
            cb.money = cb.money.add(safeDec(r.getCashWechatTotal()));
            cb.ticket += (r.getTicketCount() == null ? 0 : r.getTicketCount());
            cb.ticketAmount = cb.ticketAmount.add(safeDec(r.getTicketAmount()));
            cb.stock = cb.stock.add(safeDec(r.getStockChange()));
        }
        cb.cash = cb.cash.setScale(2, RoundingMode.HALF_UP);
        cb.wechat = cb.wechat.setScale(2, RoundingMode.HALF_UP);
        cb.money = cb.money.setScale(2, RoundingMode.HALF_UP);
        cb.ticketAmount = cb.ticketAmount.setScale(2, RoundingMode.HALF_UP);
        cb.stock = cb.stock.setScale(2, RoundingMode.HALF_UP);
        return cb;
    }

    private List<String> loadBookOptions(String currentBook) {
        Set<String> set = new LinkedHashSet<>();
        set.add(DEFAULT_BOOK);
        set.add("泸州");
        if (StringUtils.isNotBlank(currentBook)) {
            set.add(currentBook);
        }
        List<String> dbBooks = ledgerMapper.selectDistinctBooks();
        if (dbBooks != null) {
            set.addAll(dbBooks);
        }
        return new ArrayList<>(set);
    }

    private String normalizeBook(String ledgerBook) {
        return StringUtils.isBlank(ledgerBook) ? DEFAULT_BOOK : ledgerBook.trim();
    }

    private String normalizeMonth(String ledgerMonth) {
        if (StringUtils.isBlank(ledgerMonth)) {
            return YearMonth.now().format(MONTH_FMT);
        }
        return ledgerMonth.trim();
    }

    private String resolveImportMonth(List<SlMonthlyLedger> rows, String fallbackMonth) {
        Map<String, Integer> freq = new HashMap<>();
        for (SlMonthlyLedger r : rows) {
            if (StringUtils.isNotBlank(r.getLedgerMonth())) {
                freq.merge(r.getLedgerMonth(), 1, Integer::sum);
            }
        }
        return freq.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(fallbackMonth);
    }

    private String inferEntryType(String name, BigDecimal cash, BigDecimal wechat, BigDecimal total,
                                  int ticketCount, BigDecimal ticketAmount, BigDecimal outWeight,
                                  BigDecimal inWeight, BigDecimal soldWeight, BigDecimal rawStock) {
        if ("初始值".equals(name) || name.contains("期初")) {
            return TYPE_OPENING;
        }
        if (outWeight.compareTo(BigDecimal.ZERO) > 0 || inWeight.compareTo(BigDecimal.ZERO) > 0
                || !isZero(soldWeight) || name.contains("出差") || name.contains("请假")) {
            return TYPE_SALE;
        }
        if (ticketCount < 0 || ticketAmount.compareTo(BigDecimal.ZERO) < 0) {
            return TYPE_TICKET_CLEAR;
        }
        if (total.compareTo(BigDecimal.ZERO) < 0) {
            return TYPE_CASH_OUT;
        }
        if (!isZero(cash) && !isZero(wechat) && isZero(total)) {
            return TYPE_TRANSFER;
        }
        if (isZero(total) && ticketCount == 0 && isZero(ticketAmount) && rawStock.compareTo(BigDecimal.ZERO) > 0) {
            return TYPE_STOCK_IN;
        }
        if (isZero(total) && ticketCount == 0 && isZero(ticketAmount) && rawStock.compareTo(BigDecimal.ZERO) < 0) {
            return TYPE_STOCK_ADJUST;
        }
        return TYPE_EXTRA_INCOME;
    }

    private Map<String, Integer> buildHeaderColumnMap(Row headerRow) {
        Map<String, Integer> map = new HashMap<>();
        for (int c = 0; c < headerRow.getLastCellNum(); c++) {
            String title = readString(headerRow.getCell(c));
            if (StringUtils.isNotBlank(title)) {
                map.put(title.trim(), c);
            }
        }
        return map;
    }

    private Cell getCell(Row row, Map<String, Integer> colMap, String colName) {
        Integer idx = colMap.get(colName);
        return idx == null ? null : row.getCell(idx);
    }

    private String readString(Cell cell) {
        if (cell == null) {
            return "";
        }
        CellType type = cell.getCellType();
        if (type == CellType.FORMULA) {
            type = cell.getCachedFormulaResultType();
        }
        switch (type) {
            case STRING:
                return cell.getStringCellValue().trim();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    LocalDate ld = cell.getDateCellValue().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
                    return ld.format(DATE_FMT);
                }
                double val = cell.getNumericCellValue();
                if (val == Math.floor(val)) {
                    return String.valueOf((long) val);
                }
                return BigDecimal.valueOf(val).stripTrailingZeros().toPlainString();
            case BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());
            default:
                return "";
        }
    }

    private LocalDate readLocalDate(Cell cell) {
        if (cell == null) {
            return null;
        }
        CellType type = cell.getCellType();
        if (type == CellType.FORMULA) {
            type = cell.getCachedFormulaResultType();
        }
        if (type == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            return cell.getDateCellValue().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        }
        String str = readString(cell);
        if (StringUtils.isBlank(str)) {
            return null;
        }
        str = str.replace("/", "-").trim();
        if (str.length() >= 10) {
            str = str.substring(0, 10);
        }
        try {
            return LocalDate.parse(str, DATE_FMT);
        } catch (Exception e) {
            return null;
        }
    }

    private BigDecimal readDecimal(Cell cell) {
        if (cell == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        CellType type = cell.getCellType();
        if (type == CellType.FORMULA) {
            type = cell.getCachedFormulaResultType();
        }
        try {
            if (type == CellType.NUMERIC) {
                return BigDecimal.valueOf(cell.getNumericCellValue()).setScale(2, RoundingMode.HALF_UP);
            }
            if (type == CellType.STRING) {
                String s = cell.getStringCellValue().trim();
                if (StringUtils.isBlank(s)) {
                    return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
                }
                return new BigDecimal(s).setScale(2, RoundingMode.HALF_UP);
            }
        } catch (Exception ignored) {
        }
        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    private int readInteger(Cell cell) {
        return readDecimal(cell).setScale(0, RoundingMode.HALF_UP).intValue();
    }

    private BigDecimal safeDec(BigDecimal value) {
        return value == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : value.setScale(2, RoundingMode.HALF_UP);
    }

    private boolean isZero(BigDecimal value) {
        return value == null || value.compareTo(BigDecimal.ZERO) == 0;
    }

    private String safeUsername() {
        try {
            return SecurityUtils.getUsername();
        } catch (Exception e) {
            return "admin";
        }
    }

    private String entryTypeLabel(String type) {
        if (TYPE_OPENING.equals(type)) return "期初结转";
        if (TYPE_SALE.equals(type)) return "员工销售";
        if (TYPE_TICKET_CLEAR.equals(type)) return "商家消票";
        if (TYPE_EXTRA_INCOME.equals(type)) return "额外收款";
        if (TYPE_CASH_OUT.equals(type)) return "资金转出/开支";
        if (TYPE_TRANSFER.equals(type)) return "内部互转";
        if (TYPE_STOCK_IN.equals(type)) return "采购入库";
        if (TYPE_STOCK_ADJUST.equals(type)) return "盘库/报损";
        return type == null ? "" : type;
    }

    private CellStyle createHeaderStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setFillForegroundColor(IndexedColors.PALE_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        setAllBorders(style);
        Font font = wb.createFont();
        font.setBold(true);
        style.setFont(font);
        return style;
    }

    private CellStyle createDataStyle(Workbook wb, HorizontalAlignment align) {
        CellStyle style = wb.createCellStyle();
        style.setAlignment(align);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        setAllBorders(style);
        return style;
    }

    private CellStyle createNumberStyle(Workbook wb) {
        CellStyle style = createDataStyle(wb, HorizontalAlignment.RIGHT);
        style.setDataFormat(wb.createDataFormat().getFormat("0.##"));
        return style;
    }

    private CellStyle createTotalStyle(Workbook wb) {
        CellStyle style = createDataStyle(wb, HorizontalAlignment.RIGHT);
        style.setFillForegroundColor(IndexedColors.LEMON_CHIFFON.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setDataFormat(wb.createDataFormat().getFormat("0.##"));
        Font font = wb.createFont();
        font.setBold(true);
        style.setFont(font);
        return style;
    }

    private void setAllBorders(CellStyle style) {
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
    }

    private void setTextCell(Row row, int col, String value, CellStyle style) {
        Cell cell = row.createCell(col);
        cell.setCellValue(value == null ? "" : value);
        cell.setCellStyle(style);
    }

    private void setNumCell(Row row, int col, BigDecimal value, CellStyle style) {
        Cell cell = row.createCell(col);
        cell.setCellValue(value == null ? 0D : value.doubleValue());
        cell.setCellStyle(style);
    }

    private void setIntCell(Row row, int col, Integer value, CellStyle style) {
        Cell cell = row.createCell(col);
        cell.setCellValue(value == null ? 0 : value);
        cell.setCellStyle(style);
    }
}
