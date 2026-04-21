package com.xiaodada.pay.intf.DO;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

@Setter
@Getter
@ToString
public class PayChannelDO {
	private int userId;
	private int orderId;
	private int payChannel;
	private int payMethod;
	private int payPlatform;
	private int unipayId;
	private BigDecimal amount;
	private String userIp;
    private Long expireAt;
}
