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
public class PayRefund {
    private int id;
    private int payOrderId;
    private String tradeNo;
    private String outTradeNo;
    private Integer engineId;
    private Integer unipayId;
    private int payChannel;
    private int payMethod;
    private BigDecimal payAmount;
    private int refundType;
    private int status;
    private String reason;
    private int retryCount;
    private String lastResponse;
    private String operator;
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date addTime;
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;
}
