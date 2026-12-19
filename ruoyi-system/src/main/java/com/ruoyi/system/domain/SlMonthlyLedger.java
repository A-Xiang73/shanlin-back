package com.ruoyi.system.domain;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

/**
 * 月度经营总账明细对象 sl_monthly_ledger
 */
public class SlMonthlyLedger implements Serializable {
    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 账套/分部（默认 宜宾） */
    private String ledgerBook;

    /** 所属账期 yyyy-MM */
    private String ledgerMonth;

    /** 业务日期 yyyy-MM-dd */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate bizDate;

    /** 业务类型：OPENING / SALE / TICKET_CLEAR / EXTRA_INCOME / CASH_OUT / TRANSFER / STOCK_IN / STOCK_ADJUST */
    private String entryType;

    /** 名称/摘要 */
    private String subjectName;

    /** 关联员工ID */
    private Long employeeId;

    /** 关联商家ID */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long customerId;

    /** 现金 */
    private BigDecimal cashAmount;

    /** 微信 */
    private BigDecimal wechatAmount;

    /** 现金+微信 */
    private BigDecimal cashWechatTotal;

    /** 票张数（开票正、消票负） */
    private Integer ticketCount;

    /** 票钱（开票正、消票负） */
    private BigDecimal ticketAmount;

    /** 出库重量(斤) */
    private BigDecimal outWeight;

    /** 入库/退回重量(斤) */
    private BigDecimal inWeight;

    /** 卖出重量(斤) */
    private BigDecimal soldWeight;

    /** 误差(斤) */
    private BigDecimal weightError;

    /** 库存变动(斤) */
    private BigDecimal stockChange;

    /** 损蛋卖出(斤) */
    private BigDecimal damagedSoldWeight;

    /** 不计入提成好蛋(斤) */
    private BigDecimal noCommissionWeight;

    /** 进货数量(件) */
    private Integer purchaseBoxes;

    /** 来源 */
    private String sourceType;

    /** 来源关联ID */
    private String sourceRefId;

    /** 同日排序 */
    private Integer sortOrder;

    /** 备注 */
    private String remark;

    private String createBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    private String updateBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;

    private Integer deleted;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getLedgerBook() {
        return ledgerBook;
    }

    public void setLedgerBook(String ledgerBook) {
        this.ledgerBook = ledgerBook;
    }

    public String getLedgerMonth() {
        return ledgerMonth;
    }

    public void setLedgerMonth(String ledgerMonth) {
        this.ledgerMonth = ledgerMonth;
    }

    public LocalDate getBizDate() {
        return bizDate;
    }

    public void setBizDate(LocalDate bizDate) {
        this.bizDate = bizDate;
    }

    public String getEntryType() {
        return entryType;
    }

    public void setEntryType(String entryType) {
        this.entryType = entryType;
    }

    public String getSubjectName() {
        return subjectName;
    }

    public void setSubjectName(String subjectName) {
        this.subjectName = subjectName;
    }

    public Long getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(Long employeeId) {
        this.employeeId = employeeId;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public BigDecimal getCashAmount() {
        return cashAmount;
    }

    public void setCashAmount(BigDecimal cashAmount) {
        this.cashAmount = cashAmount;
    }

    public BigDecimal getWechatAmount() {
        return wechatAmount;
    }

    public void setWechatAmount(BigDecimal wechatAmount) {
        this.wechatAmount = wechatAmount;
    }

    public BigDecimal getCashWechatTotal() {
        return cashWechatTotal;
    }

    public void setCashWechatTotal(BigDecimal cashWechatTotal) {
        this.cashWechatTotal = cashWechatTotal;
    }

    public Integer getTicketCount() {
        return ticketCount;
    }

    public void setTicketCount(Integer ticketCount) {
        this.ticketCount = ticketCount;
    }

    public BigDecimal getTicketAmount() {
        return ticketAmount;
    }

    public void setTicketAmount(BigDecimal ticketAmount) {
        this.ticketAmount = ticketAmount;
    }

    public BigDecimal getOutWeight() {
        return outWeight;
    }

    public void setOutWeight(BigDecimal outWeight) {
        this.outWeight = outWeight;
    }

    public BigDecimal getInWeight() {
        return inWeight;
    }

    public void setInWeight(BigDecimal inWeight) {
        this.inWeight = inWeight;
    }

    public BigDecimal getSoldWeight() {
        return soldWeight;
    }

    public void setSoldWeight(BigDecimal soldWeight) {
        this.soldWeight = soldWeight;
    }

    public BigDecimal getWeightError() {
        return weightError;
    }

    public void setWeightError(BigDecimal weightError) {
        this.weightError = weightError;
    }

    public BigDecimal getStockChange() {
        return stockChange;
    }

    public void setStockChange(BigDecimal stockChange) {
        this.stockChange = stockChange;
    }

    public BigDecimal getDamagedSoldWeight() {
        return damagedSoldWeight;
    }

    public void setDamagedSoldWeight(BigDecimal damagedSoldWeight) {
        this.damagedSoldWeight = damagedSoldWeight;
    }

    public BigDecimal getNoCommissionWeight() {
        return noCommissionWeight;
    }

    public void setNoCommissionWeight(BigDecimal noCommissionWeight) {
        this.noCommissionWeight = noCommissionWeight;
    }

    public Integer getPurchaseBoxes() {
        return purchaseBoxes;
    }

    public void setPurchaseBoxes(Integer purchaseBoxes) {
        this.purchaseBoxes = purchaseBoxes;
    }

    public String getSourceType() {
        return sourceType;
    }

    public void setSourceType(String sourceType) {
        this.sourceType = sourceType;
    }

    public String getSourceRefId() {
        return sourceRefId;
    }

    public void setSourceRefId(String sourceRefId) {
        this.sourceRefId = sourceRefId;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public String getCreateBy() {
        return createBy;
    }

    public void setCreateBy(String createBy) {
        this.createBy = createBy;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    public String getUpdateBy() {
        return updateBy;
    }

    public void setUpdateBy(String updateBy) {
        this.updateBy = updateBy;
    }

    public Date getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime) {
        this.updateTime = updateTime;
    }

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }
}
