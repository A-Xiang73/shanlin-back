package com.ruoyi.system.domain.vo;

import java.math.BigDecimal;
import java.util.List;

/**
 * 每日汇总看板响应（对应 Excel《每日汇总》页 + 顶部快照 + 期初核对）
 */
public class MonthlyLedgerDailyVo {

    private String ledgerBook;
    private String ledgerMonth;
    private OpeningCheckVo openingCheck;
    private List<DailyRowVo> dailyRows;
    private List<DailyRowVo> snapshots;
    private DailyRowVo monthTotal;
    private BigDecimal latestCashBalance = BigDecimal.ZERO;
    private BigDecimal latestWechatBalance = BigDecimal.ZERO;

    public static class OpeningCheckVo {
        private boolean hasOpeningRow;
        private Integer openingTicket = 0;
        private BigDecimal openingTicketAmount = BigDecimal.ZERO;
        private BigDecimal openingCash = BigDecimal.ZERO;
        private BigDecimal openingWechat = BigDecimal.ZERO;
        private BigDecimal openingMoney = BigDecimal.ZERO;
        private BigDecimal openingStock = BigDecimal.ZERO;

        private String prevMonth;
        private boolean hasPrevMonthData;
        private Integer prevClosingTicket = 0;
        private BigDecimal prevClosingTicketAmount = BigDecimal.ZERO;
        private BigDecimal prevClosingCash = BigDecimal.ZERO;
        private BigDecimal prevClosingWechat = BigDecimal.ZERO;
        private BigDecimal prevClosingMoney = BigDecimal.ZERO;
        private BigDecimal prevClosingStock = BigDecimal.ZERO;
        private boolean matchedPrevMonth = true;

        public boolean isHasOpeningRow() {
            return hasOpeningRow;
        }

        public void setHasOpeningRow(boolean hasOpeningRow) {
            this.hasOpeningRow = hasOpeningRow;
        }

        public Integer getOpeningTicket() {
            return openingTicket;
        }

        public void setOpeningTicket(Integer openingTicket) {
            this.openingTicket = openingTicket;
        }

        public BigDecimal getOpeningTicketAmount() {
            return openingTicketAmount;
        }

        public void setOpeningTicketAmount(BigDecimal openingTicketAmount) {
            this.openingTicketAmount = openingTicketAmount;
        }

        public BigDecimal getOpeningCash() {
            return openingCash;
        }

        public void setOpeningCash(BigDecimal openingCash) {
            this.openingCash = openingCash;
        }

        public BigDecimal getOpeningWechat() {
            return openingWechat;
        }

        public void setOpeningWechat(BigDecimal openingWechat) {
            this.openingWechat = openingWechat;
        }

        public BigDecimal getOpeningMoney() {
            return openingMoney;
        }

        public void setOpeningMoney(BigDecimal openingMoney) {
            this.openingMoney = openingMoney;
        }

        public BigDecimal getOpeningStock() {
            return openingStock;
        }

        public void setOpeningStock(BigDecimal openingStock) {
            this.openingStock = openingStock;
        }

        public String getPrevMonth() {
            return prevMonth;
        }

        public void setPrevMonth(String prevMonth) {
            this.prevMonth = prevMonth;
        }

        public boolean isHasPrevMonthData() {
            return hasPrevMonthData;
        }

        public void setHasPrevMonthData(boolean hasPrevMonthData) {
            this.hasPrevMonthData = hasPrevMonthData;
        }

        public Integer getPrevClosingTicket() {
            return prevClosingTicket;
        }

        public void setPrevClosingTicket(Integer prevClosingTicket) {
            this.prevClosingTicket = prevClosingTicket;
        }

        public BigDecimal getPrevClosingTicketAmount() {
            return prevClosingTicketAmount;
        }

        public void setPrevClosingTicketAmount(BigDecimal prevClosingTicketAmount) {
            this.prevClosingTicketAmount = prevClosingTicketAmount;
        }

        public BigDecimal getPrevClosingCash() {
            return prevClosingCash;
        }

        public void setPrevClosingCash(BigDecimal prevClosingCash) {
            this.prevClosingCash = prevClosingCash;
        }

        public BigDecimal getPrevClosingWechat() {
            return prevClosingWechat;
        }

        public void setPrevClosingWechat(BigDecimal prevClosingWechat) {
            this.prevClosingWechat = prevClosingWechat;
        }

        public BigDecimal getPrevClosingMoney() {
            return prevClosingMoney;
        }

        public void setPrevClosingMoney(BigDecimal prevClosingMoney) {
            this.prevClosingMoney = prevClosingMoney;
        }

        public BigDecimal getPrevClosingStock() {
            return prevClosingStock;
        }

        public void setPrevClosingStock(BigDecimal prevClosingStock) {
            this.prevClosingStock = prevClosingStock;
        }

        public boolean isMatchedPrevMonth() {
            return matchedPrevMonth;
        }

        public void setMatchedPrevMonth(boolean matchedPrevMonth) {
            this.matchedPrevMonth = matchedPrevMonth;
        }
    }

    public static class DailyRowVo {
        private String bizDate;
        private boolean hasData;
        /** 开票张数 */
        private Integer issueTicket = 0;
        /** 消票张数（正数展示） */
        private Integer clearTicket = 0;
        /** 开票金额 */
        private BigDecimal issueTicketAmount = BigDecimal.ZERO;
        /** 消票金额（正数展示） */
        private BigDecimal clearTicketAmount = BigDecimal.ZERO;
        /** 票余额 */
        private Integer ticketBalance = 0;
        /** 票钱余额 */
        private BigDecimal ticketAmountBalance = BigDecimal.ZERO;
        /** 业务收款 */
        private BigDecimal businessReceive = BigDecimal.ZERO;
        /** 额外收钱 */
        private BigDecimal extraReceive = BigDecimal.ZERO;
        /** 当日收现 */
        private BigDecimal dailyReceive = BigDecimal.ZERO;
        /** 资金转出转入 */
        private BigDecimal cashTransfer = BigDecimal.ZERO;
        /** 净现金流 */
        private BigDecimal netCashFlow = BigDecimal.ZERO;
        /** 钱余额 */
        private BigDecimal moneyBalance = BigDecimal.ZERO;
        /** 现金余额 */
        private BigDecimal cashBalance = BigDecimal.ZERO;
        /** 微信余额 */
        private BigDecimal wechatBalance = BigDecimal.ZERO;
        /** 库存余额 */
        private BigDecimal stockBalance = BigDecimal.ZERO;
        /** 卖出(斤) */
        private BigDecimal soldWeight = BigDecimal.ZERO;
        /** 损蛋(斤) */
        private BigDecimal damagedSoldWeight = BigDecimal.ZERO;
        /** 误差(斤) */
        private BigDecimal weightError = BigDecimal.ZERO;
        /** 不计入提成好蛋(斤) */
        private BigDecimal noCommissionWeight = BigDecimal.ZERO;

        public String getBizDate() {
            return bizDate;
        }

        public void setBizDate(String bizDate) {
            this.bizDate = bizDate;
        }

        public boolean isHasData() {
            return hasData;
        }

        public void setHasData(boolean hasData) {
            this.hasData = hasData;
        }

        public Integer getIssueTicket() {
            return issueTicket;
        }

        public void setIssueTicket(Integer issueTicket) {
            this.issueTicket = issueTicket;
        }

        public Integer getClearTicket() {
            return clearTicket;
        }

        public void setClearTicket(Integer clearTicket) {
            this.clearTicket = clearTicket;
        }

        public BigDecimal getIssueTicketAmount() {
            return issueTicketAmount;
        }

        public void setIssueTicketAmount(BigDecimal issueTicketAmount) {
            this.issueTicketAmount = issueTicketAmount;
        }

        public BigDecimal getClearTicketAmount() {
            return clearTicketAmount;
        }

        public void setClearTicketAmount(BigDecimal clearTicketAmount) {
            this.clearTicketAmount = clearTicketAmount;
        }

        public Integer getTicketBalance() {
            return ticketBalance;
        }

        public void setTicketBalance(Integer ticketBalance) {
            this.ticketBalance = ticketBalance;
        }

        public BigDecimal getTicketAmountBalance() {
            return ticketAmountBalance;
        }

        public void setTicketAmountBalance(BigDecimal ticketAmountBalance) {
            this.ticketAmountBalance = ticketAmountBalance;
        }

        public BigDecimal getBusinessReceive() {
            return businessReceive;
        }

        public void setBusinessReceive(BigDecimal businessReceive) {
            this.businessReceive = businessReceive;
        }

        public BigDecimal getExtraReceive() {
            return extraReceive;
        }

        public void setExtraReceive(BigDecimal extraReceive) {
            this.extraReceive = extraReceive;
        }

        public BigDecimal getDailyReceive() {
            return dailyReceive;
        }

        public void setDailyReceive(BigDecimal dailyReceive) {
            this.dailyReceive = dailyReceive;
        }

        public BigDecimal getCashTransfer() {
            return cashTransfer;
        }

        public void setCashTransfer(BigDecimal cashTransfer) {
            this.cashTransfer = cashTransfer;
        }

        public BigDecimal getNetCashFlow() {
            return netCashFlow;
        }

        public void setNetCashFlow(BigDecimal netCashFlow) {
            this.netCashFlow = netCashFlow;
        }

        public BigDecimal getMoneyBalance() {
            return moneyBalance;
        }

        public void setMoneyBalance(BigDecimal moneyBalance) {
            this.moneyBalance = moneyBalance;
        }

        public BigDecimal getCashBalance() {
            return cashBalance;
        }

        public void setCashBalance(BigDecimal cashBalance) {
            this.cashBalance = cashBalance;
        }

        public BigDecimal getWechatBalance() {
            return wechatBalance;
        }

        public void setWechatBalance(BigDecimal wechatBalance) {
            this.wechatBalance = wechatBalance;
        }

        public BigDecimal getStockBalance() {
            return stockBalance;
        }

        public void setStockBalance(BigDecimal stockBalance) {
            this.stockBalance = stockBalance;
        }

        public BigDecimal getSoldWeight() {
            return soldWeight;
        }

        public void setSoldWeight(BigDecimal soldWeight) {
            this.soldWeight = soldWeight;
        }

        public BigDecimal getDamagedSoldWeight() {
            return damagedSoldWeight;
        }

        public void setDamagedSoldWeight(BigDecimal damagedSoldWeight) {
            this.damagedSoldWeight = damagedSoldWeight;
        }

        public BigDecimal getWeightError() {
            return weightError;
        }

        public void setWeightError(BigDecimal weightError) {
            this.weightError = weightError;
        }

        public BigDecimal getNoCommissionWeight() {
            return noCommissionWeight;
        }

        public void setNoCommissionWeight(BigDecimal noCommissionWeight) {
            this.noCommissionWeight = noCommissionWeight;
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

    public OpeningCheckVo getOpeningCheck() {
        return openingCheck;
    }

    public void setOpeningCheck(OpeningCheckVo openingCheck) {
        this.openingCheck = openingCheck;
    }

    public List<DailyRowVo> getDailyRows() {
        return dailyRows;
    }

    public void setDailyRows(List<DailyRowVo> dailyRows) {
        this.dailyRows = dailyRows;
    }

    public List<DailyRowVo> getSnapshots() {
        return snapshots;
    }

    public void setSnapshots(List<DailyRowVo> snapshots) {
        this.snapshots = snapshots;
    }

    public DailyRowVo getMonthTotal() {
        return monthTotal;
    }

    public void setMonthTotal(DailyRowVo monthTotal) {
        this.monthTotal = monthTotal;
    }

    public BigDecimal getLatestCashBalance() {
        return latestCashBalance;
    }

    public void setLatestCashBalance(BigDecimal latestCashBalance) {
        this.latestCashBalance = latestCashBalance;
    }

    public BigDecimal getLatestWechatBalance() {
        return latestWechatBalance;
    }

    public void setLatestWechatBalance(BigDecimal latestWechatBalance) {
        this.latestWechatBalance = latestWechatBalance;
    }
}
