package com.xiaodada.pay.intf.DO;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
public class ChannelTradeQueryResultDO {

    public enum ChannelTradeStatus {
        SUCCESS,
        WAITING,
        CLOSED,
        FAILED,
        UNKNOWN
    }

    private boolean querySuccess;
    private ChannelTradeStatus tradeStatus;
    private String channelTradeNo;
    private String merchantTradeNo;
    private String rawStatus;
    private String message;

    public static ChannelTradeQueryResultDO fail(String message) {
        ChannelTradeQueryResultDO result = new ChannelTradeQueryResultDO();
        result.setQuerySuccess(false);
        result.setTradeStatus(ChannelTradeStatus.UNKNOWN);
        result.setMessage(message);
        return result;
    }
}
