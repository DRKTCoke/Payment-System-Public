package com.xiaodada.pay.intf.entity;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;

@Getter
@Setter
@ToString
public class PayChannelAudit {
	private int id ;
	private int userId;
	private int orderId;
	private int engineId;
	private int payChannel;
	private int payMethod;
	private BigDecimal payAmount;
	private int status;
	private String tradeNo;
	private String outTradeNo;
	private int source;
	private String msg;
	private Date addTime;
	private Date updateTime;
	private String userIp;
	private String partnerId;
	
}
