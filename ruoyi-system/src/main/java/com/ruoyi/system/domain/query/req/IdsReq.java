package com.ruoyi.system.domain.query.req;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonFormat;

public class IdsReq {

    private List<Long> ids;

    /** 可选交票日期（不传默认当天） */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate outTicketTime;

    /** 可选打款日期（不传默认当天） */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate paidTime;

    /** 可选部分打款金额 */
    private BigDecimal paidAmount;

    /** 可选交票/打款备注 */
    private String remark;

    public List<Long> getIds() {
        return ids;
    }

    public void setIds(List<Long> ids) {
        this.ids = ids;
    }

    public LocalDate getOutTicketTime() {
        return outTicketTime;
    }

    public void setOutTicketTime(LocalDate outTicketTime) {
        this.outTicketTime = outTicketTime;
    }

    public LocalDate getPaidTime() {
        return paidTime;
    }

    public void setPaidTime(LocalDate paidTime) {
        this.paidTime = paidTime;
    }

    public BigDecimal getPaidAmount() {
        return paidAmount;
    }

    public void setPaidAmount(BigDecimal paidAmount) {
        this.paidAmount = paidAmount;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }
}
