package com.xiaodada.pay.intf.enums;

public enum RefundStatusEnum {

    Init(0, "初始化"),
    WaitRefund(1, "待退款"),
    Refunding(2, "退款中"),
    RefundSuccess(3, "退款成功"),
    RefundFail(4, "退款失败"),
    Ignored(5, "已忽略");

    private int id;
    private String name;

    RefundStatusEnum(int id, String name) {
        this.id = id;
        this.name = name;
    }

    public static RefundStatusEnum getById(int id) {
        for (RefundStatusEnum refundStatusEnum : RefundStatusEnum.values()) {
            if (refundStatusEnum.getId() == id) {
                return refundStatusEnum;
            }
        }
        return null;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
