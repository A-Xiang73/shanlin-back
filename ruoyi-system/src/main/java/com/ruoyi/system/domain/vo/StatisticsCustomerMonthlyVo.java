package com.ruoyi.system.domain.vo;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 商家按月份对账汇总。
 */
public class StatisticsCustomerMonthlyVo extends StatisticsCustomerDataVo {

    private String month;

    private BigDecimal unsubmittedMoney;

    private BigDecimal submittedUnpaidMoney;

    private Integer unsubmittedTicket;

    private Integer submittedUnpaidTicket;

    private String paymentStatus;

    private List<StatisticsCustomerBillDetailVo> details = new ArrayList<>();

    public String getMonth() {
        return month;
    }

    public void setMonth(String month) {
        this.month = month;
    }

    public BigDecimal getUnsubmittedMoney() {
        return unsubmittedMoney;
    }

    public void setUnsubmittedMoney(BigDecimal unsubmittedMoney) {
        this.unsubmittedMoney = unsubmittedMoney;
    }

    public BigDecimal getSubmittedUnpaidMoney() {
        return submittedUnpaidMoney;
    }

    public void setSubmittedUnpaidMoney(BigDecimal submittedUnpaidMoney) {
        this.submittedUnpaidMoney = submittedUnpaidMoney;
    }

    public Integer getUnsubmittedTicket() {
        return unsubmittedTicket;
    }

    public void setUnsubmittedTicket(Integer unsubmittedTicket) {
        this.unsubmittedTicket = unsubmittedTicket;
    }

    public Integer getSubmittedUnpaidTicket() {
        return submittedUnpaidTicket;
    }

    public void setSubmittedUnpaidTicket(Integer submittedUnpaidTicket) {
        this.submittedUnpaidTicket = submittedUnpaidTicket;
    }

    public String getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public List<StatisticsCustomerBillDetailVo> getDetails() {
        return details;
    }

    public void setDetails(List<StatisticsCustomerBillDetailVo> details) {
        this.details = details;
    }
}
