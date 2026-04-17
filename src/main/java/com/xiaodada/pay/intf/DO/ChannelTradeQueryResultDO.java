package com.xiaodada.pay.intf.DO;

import com.xiaodada.pay.intf.enums.ChannelTradeStatusEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
public class ChannelTradeQueryResultDO {
    private boolean querySuccess;
    private boolean timeout;
    private ChannelTradeStatusEnum tradeStatus;
    private String rawCode;
    private String rawSubCode;
    private String channelTradeNo;
    private String merchantTradeNo;
    private String rawStatus;
    private String message;

    public static ChannelTradeQueryResultDO fail(String message) {
        ChannelTradeQueryResultDO result = new ChannelTradeQueryResultDO();
        result.setQuerySuccess(false);
        result.setTradeStatus(ChannelTradeStatusEnum.UNKNOWN);
        result.setMessage(message);
        return result;
    }

    public static ChannelTradeQueryResultDO timeout(String message) {
        ChannelTradeQueryResultDO result = fail(message);
        result.setTimeout(true);
        return result;
    }
}
