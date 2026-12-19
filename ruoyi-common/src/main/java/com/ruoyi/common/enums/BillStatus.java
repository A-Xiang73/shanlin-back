package com.ruoyi.common.enums;

import com.google.common.collect.Sets;

import java.util.Set;

public enum BillStatus {
    /**
     * 票据已录入，尚未交给商家对账。
     */
    UNSETTLED(0, "未交票"),

    /**
     * 已交给商家对账，等待打款结算。
     */
    SETTLING(1, "已交票"),

    /**
     * 商家已打款，票据闭环完成。
     */
    SETTLED(2, "已结算");

    private final int code;
    private final String desc;

    BillStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public int getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    public static BillStatus getByCode(int code) {
        for (BillStatus status : values()) {
            if (status.getCode() == code) {
                return status;
            }
        }
        return null;
    }

    public static String getDescByCode(Integer code) {
        if (code == null) {
            return "";
        }
        for (BillStatus status : values()) {
            if (status.getCode() == code) {
                return status.getDesc();
            }
        }
        return null;
    }

    public static boolean isValid(int code) {
        return getByCode(code) != null;
    }

    @Override
    public String toString() {
        return String.format("BillStatus{code=%d, desc='%s'}", code, desc);
    }

    public static Set<Integer> valid() {
        return Sets.newHashSet(UNSETTLED.getCode(), SETTLING.getCode());
    }

    public static Set<Integer> all() {
        return Sets.newHashSet(UNSETTLED.getCode(), SETTLING.getCode(), SETTLED.getCode());
    }

    public static Set<Integer> invalid() {
        return Sets.newHashSet(SETTLED.getCode());
    }
}
