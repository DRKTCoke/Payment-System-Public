package com.xiaodada.pay.intf.DO;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
public class PaymentStatusQueryResultDO {
    private int orderId;
    private int localStatus;
    private String localStatusName;
    private boolean reconciled;
    private ChannelTradeQueryResultDO channelResult;
    private String message;
}
