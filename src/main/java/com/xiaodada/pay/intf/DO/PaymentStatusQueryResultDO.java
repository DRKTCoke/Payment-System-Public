package com.xiaodada.pay.intf.DO;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
public class PaymentStatusQueryResultDO {
    public enum QueryConclusion {
        SUCCESS,
        NOT_PAID,
        CLOSED,
        UNKNOWN,
        ERROR
    }

    private int orderId;
    private int localStatus;
    private String localStatusName;
    private boolean reconciled;
    private QueryConclusion queryConclusion;
    private ChannelTradeQueryResultDO channelResult;
    private String message;
}
