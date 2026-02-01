package com.xiaodada.pay.intf.entity;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;

/**
 * *@author seunjjs
 */
@Getter
@Setter
@ToString
public class PayEngine {
	private int id;
	private int orderId;
	private int unipayId;
	private int mainEngineId;
	private int userId;
	private int engineType;
	private BigDecimal amount;
	private int status;
	private String desc;
	private Date addTime;
	private Date updateTime;
	private String userIp;

	
}