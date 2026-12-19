package com.ruoyi.system.domain.vo;

import java.math.BigDecimal;
import java.util.List;

import com.ruoyi.system.domain.SlMonthlyLedger;

/**
 * 月度账本明细列表 + 动态汇总响应
 */
public class MonthlyLedgerListVo {

    private String ledgerBook;
    private String ledgerMonth;
    private List<SlMonthlyLedger> rows;
    private SubtotalVo subtotal;
    private List<String> books;

    public static class SubtotalVo {
        private BigDecimal cashWechatTotal = BigDecimal.ZERO;
        private BigDecimal cashAmount = BigDecimal.ZERO;
        private BigDecimal wechatAmount = BigDecimal.ZERO;
        private Integer ticketCount = 0;
        private BigDecimal ticketAmount = BigDecimal.ZERO;
        private BigDecimal outWeight = BigDecimal.ZERO;
        private BigDecimal inWeight = BigDecimal.ZERO;
        private BigDecimal soldWeight = BigDecimal.ZERO;
        private BigDecimal weightError = BigDecimal.ZERO;
        private BigDecimal stockChange = BigDecimal.ZERO;
        private BigDecimal damagedSoldWeight = BigDecimal.ZERO;
        private BigDecimal noCommissionWeight = BigDecimal.ZERO;
        private Integer purchaseBoxes = 0;

        public BigDecimal getCashWechatTotal() {
            return cashWechatTotal;
        }

        public void setCashWechatTotal(BigDecimal cashWechatTotal) {
            this.cashWechatTotal = cashWechatTotal;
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

    public List<SlMonthlyLedger> getRows() {
        return rows;
    }

    public void setRows(List<SlMonthlyLedger> rows) {
        this.rows = rows;
    }

    public SubtotalVo getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(SubtotalVo subtotal) {
        this.subtotal = subtotal;
    }

    public List<String> getBooks() {
        return books;
    }

    public void setBooks(List<String> books) {
        this.books = books;
    }
}
