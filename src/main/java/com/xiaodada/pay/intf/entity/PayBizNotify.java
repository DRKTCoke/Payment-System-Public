package com.xiaodada.pay.intf.entity;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.Date;

@Setter
@Getter
@ToString
public class PayBizNotify {
    private int id;
    private int payOrderId;
    private int bizId;
    private int bizOrderId;
    private int userId;
    private String callbackUrl;
    private String amount;
    private int status;
    private int notifyStatus;
    private int notifyCount;
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date nextNotifyTime;
    private String lastResponse;
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date addTime;
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;
}
