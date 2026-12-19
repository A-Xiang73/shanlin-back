package com.ruoyi.system.domain.vo;

import java.math.BigDecimal;

/**
 * 首页票据提醒行。
 */
public class TicketReminderItemVo {

    private String recordId;

    private String customerId;

    private String customerName;

    private String month;

    private String outTicketTime;

    private Integer outTicketDays;

    private Integer billCount;

    private Integer ticketCount;

    private BigDecimal amount;

    public String getRecordId() {
        return recordId;
    }

    public void setRecordId(String recordId) {
        this.recordId = recordId;
    }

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

    public String getMonth() {
        return month;
    }

    public void setMonth(String month) {
        this.month = month;
    }

    public String getOutTicketTime() {
        return outTicketTime;
    }

    public void setOutTicketTime(String outTicketTime) {
        this.outTicketTime = outTicketTime;
    }

    public Integer getOutTicketDays() {
        return outTicketDays;
    }

    public void setOutTicketDays(Integer outTicketDays) {
        this.outTicketDays = outTicketDays;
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

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }
}
