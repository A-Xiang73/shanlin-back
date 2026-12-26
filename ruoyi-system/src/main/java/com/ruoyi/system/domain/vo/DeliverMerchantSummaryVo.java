package com.ruoyi.system.domain.vo;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 交票记录 - 按商家维度汇总视图对象
 */
public class DeliverMerchantSummaryVo {

    private SummaryVo summary = new SummaryVo();

    private List<MerchantRowVo> rows = new ArrayList<>();

    private Long total = 0L;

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

    public Long getTotal() {
        return total;
    }

    public void setTotal(Long total) {
        this.total = total;
    }

    public static class SummaryVo {
        private Integer merchantCount = 0;
        private Integer pendingMerchantCount = 0;
        private Integer totalDeliverTimes = 0;
        private Integer unpaidBillCount = 0;
        private Integer unpaidTicketCount = 0;
        private BigDecimal unpaidAmount = BigDecimal.ZERO;
        private Integer paidTicketCount = 0;
        private BigDecimal paidAmount = BigDecimal.ZERO;

        public Integer getMerchantCount() {
            return merchantCount;
        }

        public void setMerchantCount(Integer merchantCount) {
            this.merchantCount = merchantCount;
        }

        public Integer getPendingMerchantCount() {
            return pendingMerchantCount;
        }

        public void setPendingMerchantCount(Integer pendingMerchantCount) {
            this.pendingMerchantCount = pendingMerchantCount;
        }

        public Integer getTotalDeliverTimes() {
            return totalDeliverTimes;
        }

        public void setTotalDeliverTimes(Integer totalDeliverTimes) {
            this.totalDeliverTimes = totalDeliverTimes;
        }

        public Integer getUnpaidBillCount() {
            return unpaidBillCount;
        }

        public void setUnpaidBillCount(Integer unpaidBillCount) {
            this.unpaidBillCount = unpaidBillCount;
        }

        public Integer getUnpaidTicketCount() {
            return unpaidTicketCount;
        }

        public void setUnpaidTicketCount(Integer unpaidTicketCount) {
            this.unpaidTicketCount = unpaidTicketCount;
        }

        public BigDecimal getUnpaidAmount() {
            return unpaidAmount;
        }

        public void setUnpaidAmount(BigDecimal unpaidAmount) {
            this.unpaidAmount = unpaidAmount;
        }

        public Integer getPaidTicketCount() {
            return paidTicketCount;
        }

        public void setPaidTicketCount(Integer paidTicketCount) {
            this.paidTicketCount = paidTicketCount;
        }

        public BigDecimal getPaidAmount() {
            return paidAmount;
        }

        public void setPaidAmount(BigDecimal paidAmount) {
            this.paidAmount = paidAmount;
        }
    }

    public static class MerchantRowVo {
        private String customerId;
        private String customerName;
        private String regionName;
        /** 该商家共交了几次票（参与的有效交票批次数） */
        private Integer deliverCount = 0;
        /** 累计交票记录笔数 */
        private Integer totalBillCount = 0;
        /** 累计交票张数 */
        private Integer totalTicketCount = 0;
        /** 累计交票金额 */
        private BigDecimal totalAmount = BigDecimal.ZERO;
        /** 已打款票数 */
        private Integer paidTicketCount = 0;
        /** 已打款金额 */
        private BigDecimal paidAmount = BigDecimal.ZERO;
        /** 未打款记录笔数 */
        private Integer unpaidBillCount = 0;
        /** 剩余未打款票数 */
        private Integer unpaidTicketCount = 0;
        /** 剩余未打款金额 */
        private BigDecimal unpaidAmount = BigDecimal.ZERO;
        /** 最早未打款交票日期 (yyyy-MM-dd) */
        private String earliestUnpaidTime;
        /** 最早交票日期 (yyyy-MM-dd) */
        private String earliestDeliverTime;
        /** 最近交票日期 (yyyy-MM-dd) */
        private String latestDeliverTime;
        /** 最早未打款距今天数 */
        private Integer unpaidDays = 0;
        /** 1-待打款 2-已结清 */
        private Integer status = 1;
        /** 备注摘要 */
        private List<String> remarks = new ArrayList<>();
        /** 关联的各次交票批次明细 */
        private List<MerchantBatchVo> batches = new ArrayList<>();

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

        public String getRegionName() {
            return regionName;
        }

        public void setRegionName(String regionName) {
            this.regionName = regionName;
        }

        public Integer getDeliverCount() {
            return deliverCount;
        }

        public void setDeliverCount(Integer deliverCount) {
            this.deliverCount = deliverCount;
        }

        public Integer getTotalBillCount() {
            return totalBillCount;
        }

        public void setTotalBillCount(Integer totalBillCount) {
            this.totalBillCount = totalBillCount;
        }

        public Integer getTotalTicketCount() {
            return totalTicketCount;
        }

        public void setTotalTicketCount(Integer totalTicketCount) {
            this.totalTicketCount = totalTicketCount;
        }

        public BigDecimal getTotalAmount() {
            return totalAmount;
        }

        public void setTotalAmount(BigDecimal totalAmount) {
            this.totalAmount = totalAmount;
        }

        public Integer getPaidTicketCount() {
            return paidTicketCount;
        }

        public void setPaidTicketCount(Integer paidTicketCount) {
            this.paidTicketCount = paidTicketCount;
        }

        public BigDecimal getPaidAmount() {
            return paidAmount;
        }

        public void setPaidAmount(BigDecimal paidAmount) {
            this.paidAmount = paidAmount;
        }

        public Integer getUnpaidBillCount() {
            return unpaidBillCount;
        }

        public void setUnpaidBillCount(Integer unpaidBillCount) {
            this.unpaidBillCount = unpaidBillCount;
        }

        public Integer getUnpaidTicketCount() {
            return unpaidTicketCount;
        }

        public void setUnpaidTicketCount(Integer unpaidTicketCount) {
            this.unpaidTicketCount = unpaidTicketCount;
        }

        public BigDecimal getUnpaidAmount() {
            return unpaidAmount;
        }

        public void setUnpaidAmount(BigDecimal unpaidAmount) {
            this.unpaidAmount = unpaidAmount;
        }

        public String getEarliestUnpaidTime() {
            return earliestUnpaidTime;
        }

        public void setEarliestUnpaidTime(String earliestUnpaidTime) {
            this.earliestUnpaidTime = earliestUnpaidTime;
        }

        public String getEarliestDeliverTime() {
            return earliestDeliverTime;
        }

        public void setEarliestDeliverTime(String earliestDeliverTime) {
            this.earliestDeliverTime = earliestDeliverTime;
        }

        public String getLatestDeliverTime() {
            return latestDeliverTime;
        }

        public void setLatestDeliverTime(String latestDeliverTime) {
            this.latestDeliverTime = latestDeliverTime;
        }

        public Integer getUnpaidDays() {
            return unpaidDays;
        }

        public void setUnpaidDays(Integer unpaidDays) {
            this.unpaidDays = unpaidDays;
        }

        public Integer getStatus() {
            return status;
        }

        public void setStatus(Integer status) {
            this.status = status;
        }

        public List<String> getRemarks() {
            return remarks;
        }

        public void setRemarks(List<String> remarks) {
            this.remarks = remarks;
        }

        public List<MerchantBatchVo> getBatches() {
            return batches;
        }

        public void setBatches(List<MerchantBatchVo> batches) {
            this.batches = batches;
        }
    }

    public static class MerchantBatchVo {
        private String recordId;
        private String recordDate;
        private String createTime;
        private String operatorName;
        private String remark;
        private Integer billCount = 0;
        private Integer ticketCount = 0;
        private BigDecimal totalAmount = BigDecimal.ZERO;
        private Integer paidTicketCount = 0;
        private BigDecimal paidAmount = BigDecimal.ZERO;
        private Integer unpaidBillCount = 0;
        private Integer unpaidTicketCount = 0;
        private BigDecimal unpaidAmount = BigDecimal.ZERO;
        private Integer status = 1;
        private List<String> unpaidBillIds = new ArrayList<>();
        private List<String> allBillIds = new ArrayList<>();

        public String getRecordId() {
            return recordId;
        }

        public void setRecordId(String recordId) {
            this.recordId = recordId;
        }

        public String getRecordDate() {
            return recordDate;
        }

        public void setRecordDate(String recordDate) {
            this.recordDate = recordDate;
        }

        public String getCreateTime() {
            return createTime;
        }

        public void setCreateTime(String createTime) {
            this.createTime = createTime;
        }

        public String getOperatorName() {
            return operatorName;
        }

        public void setOperatorName(String operatorName) {
            this.operatorName = operatorName;
        }

        public String getRemark() {
            return remark;
        }

        public void setRemark(String remark) {
            this.remark = remark;
        }

        public Integer getBillCount() {
            return billCount;
        }

        public void setBillCount(Integer billCount) {
            this.billCount = billCount;
        }

        public Integer getTicketCount() {
            return ticketCount;
        }

        public void setTicketCount(Integer ticketCount) {
            this.ticketCount = ticketCount;
        }

        public BigDecimal getTotalAmount() {
            return totalAmount;
        }

        public void setTotalAmount(BigDecimal totalAmount) {
            this.totalAmount = totalAmount;
        }

        public Integer getPaidTicketCount() {
            return paidTicketCount;
        }

        public void setPaidTicketCount(Integer paidTicketCount) {
            this.paidTicketCount = paidTicketCount;
        }

        public BigDecimal getPaidAmount() {
            return paidAmount;
        }

        public void setPaidAmount(BigDecimal paidAmount) {
            this.paidAmount = paidAmount;
        }

        public Integer getUnpaidBillCount() {
            return unpaidBillCount;
        }

        public void setUnpaidBillCount(Integer unpaidBillCount) {
            this.unpaidBillCount = unpaidBillCount;
        }

        public Integer getUnpaidTicketCount() {
            return unpaidTicketCount;
        }

        public void setUnpaidTicketCount(Integer unpaidTicketCount) {
            this.unpaidTicketCount = unpaidTicketCount;
        }

        public BigDecimal getUnpaidAmount() {
            return unpaidAmount;
        }

        public void setUnpaidAmount(BigDecimal unpaidAmount) {
            this.unpaidAmount = unpaidAmount;
        }

        public Integer getStatus() {
            return status;
        }

        public void setStatus(Integer status) {
            this.status = status;
        }

        public List<String> getUnpaidBillIds() {
            return unpaidBillIds;
        }

        public void setUnpaidBillIds(List<String> unpaidBillIds) {
            this.unpaidBillIds = unpaidBillIds;
        }

        public List<String> getAllBillIds() {
            return allBillIds;
        }

        public void setAllBillIds(List<String> allBillIds) {
            this.allBillIds = allBillIds;
        }
    }
}
