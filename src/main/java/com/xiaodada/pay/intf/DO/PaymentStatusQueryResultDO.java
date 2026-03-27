package com.xiaodada.pay.intf.DO;

import com.xiaodada.pay.intf.enums.QueryConclusionEnum;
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
    private QueryConclusionEnum queryConclusion;
    private ChannelTradeQueryResultDO channelResult;
    private String message;
}
