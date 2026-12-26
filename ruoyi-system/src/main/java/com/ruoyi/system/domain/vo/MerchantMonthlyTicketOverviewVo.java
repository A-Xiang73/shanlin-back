package com.ruoyi.system.domain.vo;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 商家月度票据总览返回对象（商家 × 月份横向矩阵看板）
 */
public class MerchantMonthlyTicketOverviewVo {

    /** 当前视图展示的月份列表（yyyy-MM，按最新在左降序） */
    private List<String> months = new ArrayList<>();

    /** 全部有票据数据的月份列表（yyyy-MM，降序） */
    private List<String> allMonths = new ArrayList<>();

    /** 顶部 4 项 KPI 汇总 */
    private SummaryVo summary = new SummaryVo();

    /** 商家矩阵行列表（默认按未打款/未结清金额降序） */
    private List<MerchantRowVo> rows = new ArrayList<>();

    public List<String> getMonths() {
        return months;
    }

    public void setMonths(List<String> months) {
        this.months = months;
    }

    public List<String> getAllMonths() {
        return allMonths;
    }

    public void setAllMonths(List<String> allMonths) {
        this.allMonths = allMonths;
    }

    public SummaryVo getSummary() {
        return summary;
    }

    public void setSummary(SummaryVo summary) {
        this.summary = summary;
    }

    public List<MerchantRowVo> getRows() {
        return rows;
    }

    public void setRows(List<MerchantRowVo> rows) {
        this.rows = rows;
    }

    public static class SummaryVo {
        private BigDecimal unsettledAmount = BigDecimal.ZERO;
        private int unsettledCount = 0;

        private BigDecimal unsubmittedAmount = BigDecimal.ZERO;
        private int unsubmittedCount = 0;

        private BigDecimal unpaidAmount = BigDecimal.ZERO;
        private int unpaidCount = 0;

        private BigDecimal paidAmount = BigDecimal.ZERO;
        private int paidCount = 0;

        private int merchantCount = 0;

        public BigDecimal getUnsettledAmount() {
            return unsettledAmount;
        }

        public void setUnsettledAmount(BigDecimal unsettledAmount) {
            this.unsettledAmount = unsettledAmount;
        }

        public int getUnsettledCount() {
            return unsettledCount;
        }

        public void setUnsettledCount(int unsettledCount) {
            this.unsettledCount = unsettledCount;
        }

        public BigDecimal getUnsubmittedAmount() {
            return unsubmittedAmount;
        }

        public void setUnsubmittedAmount(BigDecimal unsubmittedAmount) {
            this.unsubmittedAmount = unsubmittedAmount;
        }

        public int getUnsubmittedCount() {
            return unsubmittedCount;
        }

        public void setUnsubmittedCount(int unsubmittedCount) {
            this.unsubmittedCount = unsubmittedCount;
        }

        public BigDecimal getUnpaidAmount() {
            return unpaidAmount;
        }

        public void setUnpaidAmount(BigDecimal unpaidAmount) {
            this.unpaidAmount = unpaidAmount;
        }

        public int getUnpaidCount() {
            return unpaidCount;
        }

        public void setUnpaidCount(int unpaidCount) {
            this.unpaidCount = unpaidCount;
        }

        public BigDecimal getPaidAmount() {
            return paidAmount;
        }

        public void setPaidAmount(BigDecimal paidAmount) {
            this.paidAmount = paidAmount;
        }

        public int getPaidCount() {
            return paidCount;
        }

        public void setPaidCount(int paidCount) {
            this.paidCount = paidCount;
        }

        public int getMerchantCount() {
            return merchantCount;
        }

        public void setMerchantCount(int merchantCount) {
            this.merchantCount = merchantCount;
        }
    }

    public static class MerchantRowVo {
        private String customerId;
        private String customerName;
        private String regionCode;
        private String regionName;

        private BigDecimal unsettledAmount = BigDecimal.ZERO;
        private int unsettledCount = 0;

        private BigDecimal unsubmittedAmount = BigDecimal.ZERO;
        private int unsubmittedCount = 0;

        private BigDecimal unpaidAmount = BigDecimal.ZERO;
        private int unpaidCount = 0;

        private BigDecimal paidAmount = BigDecimal.ZERO;
        private int paidCount = 0;

        private int totalCount = 0;
        private BigDecimal totalAmount = BigDecimal.ZERO;

        /** key = yyyy-MM */
        private Map<String, MonthCellVo> monthMap = new LinkedHashMap<>();

        public String getCustomerId() {
            return customerId;
        }

        public void setCustomerId(String customerId) {
            this.customerId = customerId;
        }

        public String getCustomerName() {
            return customerName;
        }

        public void setCustomerName(String customerName) {
            this.customerName = customerName;
        }

        public String getRegionCode() {
            return regionCode;
        }

        public void setRegionCode(String regionCode) {
            this.regionCode = regionCode;
        }

        public String getRegionName() {
            return regionName;
        }

        public void setRegionName(String regionName) {
            this.regionName = regionName;
        }

        public BigDecimal getUnsettledAmount() {
            return unsettledAmount;
        }

        public void setUnsettledAmount(BigDecimal unsettledAmount) {
            this.unsettledAmount = unsettledAmount;
        }

        public int getUnsettledCount() {
            return unsettledCount;
        }

        public void setUnsettledCount(int unsettledCount) {
            this.unsettledCount = unsettledCount;
        }

        public BigDecimal getUnsubmittedAmount() {
            return unsubmittedAmount;
        }

        public void setUnsubmittedAmount(BigDecimal unsubmittedAmount) {
            this.unsubmittedAmount = unsubmittedAmount;
        }

        public int getUnsubmittedCount() {
            return unsubmittedCount;
        }

        public void setUnsubmittedCount(int unsubmittedCount) {
            this.unsubmittedCount = unsubmittedCount;
        }

        public BigDecimal getUnpaidAmount() {
            return unpaidAmount;
        }

        public void setUnpaidAmount(BigDecimal unpaidAmount) {
            this.unpaidAmount = unpaidAmount;
        }

        public int getUnpaidCount() {
            return unpaidCount;
        }

        public void setUnpaidCount(int unpaidCount) {
            this.unpaidCount = unpaidCount;
        }

        public BigDecimal getPaidAmount() {
            return paidAmount;
        }

        public void setPaidAmount(BigDecimal paidAmount) {
            this.paidAmount = paidAmount;
        }

        public int getPaidCount() {
            return paidCount;
        }

        public void setPaidCount(int paidCount) {
            this.paidCount = paidCount;
        }

        public int getTotalCount() {
            return totalCount;
        }

        public void setTotalCount(int totalCount) {
            this.totalCount = totalCount;
        }

        public BigDecimal getTotalAmount() {
            return totalAmount;
        }

        public void setTotalAmount(BigDecimal totalAmount) {
            this.totalAmount = totalAmount;
        }

        public Map<String, MonthCellVo> getMonthMap() {
            return monthMap;
        }

        public void setMonthMap(Map<String, MonthCellVo> monthMap) {
            this.monthMap = monthMap;
        }
    }

    public static class MonthCellVo {
        private String month;
        /** unsubmitted | unpaid | partial_sub | partial_pay | paid */
        private String cellKind;

        private int totalCount = 0;
        private BigDecimal totalAmount = BigDecimal.ZERO;

        private int unsubmittedCount = 0;
        private BigDecimal unsubmittedAmount = BigDecimal.ZERO;

        private int unpaidCount = 0;
        private BigDecimal unpaidAmount = BigDecimal.ZERO;

        private int paidCount = 0;
        private BigDecimal paidAmount = BigDecimal.ZERO;

        private int unsettledCount = 0;
        private BigDecimal unsettledAmount = BigDecimal.ZERO;

        /** 最新交票日期 yyyy-MM-dd */
        private String latestOutTime;
        /** 是否包含多个不同交票日期 */
        private boolean multiOut;
        /** 最新打款日期 yyyy-MM-dd */
        private String latestPaidTime;

        /** 该商家当月全部票据明细 */
        private List<SlReceiptBillVo> bills = new ArrayList<>();

        public String getMonth() {
            return month;
        }

        public void setMonth(String month) {
            this.month = month;
        }

        public String getCellKind() {
            return cellKind;
        }

        public void setCellKind(String cellKind) {
            this.cellKind = cellKind;
        }

        public int getTotalCount() {
            return totalCount;
        }

        public void setTotalCount(int totalCount) {
            this.totalCount = totalCount;
        }

        public BigDecimal getTotalAmount() {
            return totalAmount;
        }

        public void setTotalAmount(BigDecimal totalAmount) {
            this.totalAmount = totalAmount;
        }

        public int getUnsubmittedCount() {
            return unsubmittedCount;
        }

        public void setUnsubmittedCount(int unsubmittedCount) {
            this.unsubmittedCount = unsubmittedCount;
        }

        public BigDecimal getUnsubmittedAmount() {
            return unsubmittedAmount;
        }

        public void setUnsubmittedAmount(BigDecimal unsubmittedAmount) {
            this.unsubmittedAmount = unsubmittedAmount;
        }

        public int getUnpaidCount() {
            return unpaidCount;
        }

        public void setUnpaidCount(int unpaidCount) {
            this.unpaidCount = unpaidCount;
        }

        public BigDecimal getUnpaidAmount() {
            return unpaidAmount;
        }

        public void setUnpaidAmount(BigDecimal unpaidAmount) {
            this.unpaidAmount = unpaidAmount;
        }

        public int getPaidCount() {
            return paidCount;
        }

        public void setPaidCount(int paidCount) {
            this.paidCount = paidCount;
        }

        public BigDecimal getPaidAmount() {
            return paidAmount;
        }

        public void setPaidAmount(BigDecimal paidAmount) {
            this.paidAmount = paidAmount;
        }

        public int getUnsettledCount() {
            return unsettledCount;
        }

        public void setUnsettledCount(int unsettledCount) {
            this.unsettledCount = unsettledCount;
        }

        public BigDecimal getUnsettledAmount() {
            return unsettledAmount;
        }

        public void setUnsettledAmount(BigDecimal unsettledAmount) {
            this.unsettledAmount = unsettledAmount;
        }

        public String getLatestOutTime() {
            return latestOutTime;
        }

        public void setLatestOutTime(String latestOutTime) {
            this.latestOutTime = latestOutTime;
        }

        public boolean isMultiOut() {
            return multiOut;
        }

        public void setMultiOut(boolean multiOut) {
            this.multiOut = multiOut;
        }

        public String getLatestPaidTime() {
            return latestPaidTime;
        }

        public void setLatestPaidTime(String latestPaidTime) {
            this.latestPaidTime = latestPaidTime;
        }

        public List<SlReceiptBillVo> getBills() {
            return bills;
        }

        public void setBills(List<SlReceiptBillVo> bills) {
            this.bills = bills;
        }
    }
}
