package com.xiaodada.pay.intf.entity;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;

@Setter
@Getter
@ToString
public class VipOrder {

    private int id;
    private int userId;
    private BigDecimal amount;
    private int status;
    private Date addTime;
    private Date updateTime;

}
