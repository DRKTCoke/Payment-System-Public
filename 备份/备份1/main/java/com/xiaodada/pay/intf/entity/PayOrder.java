package com.xiaodada.pay.intf.entity;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.util.Date;

@Getter
@Setter
@ToString
public class PayOrder {
    private int id;
    private int userId;
    private int bizOrderId;
    private int bizId;
    private BigDecimal amount;
    private int status;
    private String msg;
    private int platformId;
    private String callbackUrl;
    private String returnUrl;
    private String title;
    private Date addTime;
    private Date updateTime;
    private String userIp;
}
