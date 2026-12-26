package com.ruoyi.system.domain.query.req;

import com.ruoyi.common.query.PageQuery;

public class BillRecordQuery extends PageQuery {


    /**
     * 交票人id
     */
    private Long userId;
    /**
     * 交票人名称
     */
    private String nickName;

    /**
     * 商家名称
     */
    private String customerName;

    /**
     * 交票状态
     */
    private Integer status;

    /**
     * 排序字段
     */
    private String orderByColumn;

    /**
     * 排序方式
     */
    private Boolean isAsc;

    /**
     * 商家汇总排序模式: unpaidAmount_desc / unpaidAmount_asc / totalAmount_desc / time_asc / time_desc / deliverCount_desc
     */
    private String sortMode;

    public String getSortMode() {
        return sortMode;
    }

    public void setSortMode(String sortMode) {
        this.sortMode = sortMode;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    @Override
    public String getOrderByColumn() {
        return orderByColumn;
    }

    @Override
    public void setOrderByColumn(String orderByColumn) {
        this.orderByColumn = orderByColumn;
    }

    public Boolean getAsc() {
        return isAsc;
    }

    public void setAsc(Boolean asc) {
        isAsc = asc;
    }

    public String getNickName() {
        return nickName;
    }

    public void setNickName(String nickName) {
        this.nickName = nickName;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }
}
