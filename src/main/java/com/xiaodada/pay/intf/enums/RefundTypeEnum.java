package com.xiaodada.pay.intf.enums;

public enum RefundTypeEnum {

    NormalRefund(1, "正常退款"),
    DuplicatePaymentRefund(2, "重复支付退款");

    private int id;
    private String name;

    RefundTypeEnum(int id, String name) {
        this.id = id;
        this.name = name;
    }

    public static RefundTypeEnum getById(int id) {
        for (RefundTypeEnum refundTypeEnum : RefundTypeEnum.values()) {
            if (refundTypeEnum.getId() == id) {
                return refundTypeEnum;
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
