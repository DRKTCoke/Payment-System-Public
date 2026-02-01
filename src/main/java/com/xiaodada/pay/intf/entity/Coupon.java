package com.xiaodada.pay.intf.entity;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;

@Getter
@Setter
@ToString
public class Coupon {
    private int id;
    private String name;
    private BigDecimal useAmountLimit;
    private BigDecimal amount;
    private int status;
    private int bizId;
    private int validDay;
    private Date addTime;
    private Date updateTime;
}
