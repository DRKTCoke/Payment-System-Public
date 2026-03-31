package com.xiaodada.pay.service.pay.channel;

import com.xiaodada.pay.intf.DO.ChannelTradeQueryResultDO;
import com.xiaodada.pay.intf.entity.PayChannelAudit;
import com.xiaodada.pay.intf.enums.PayChannelEnum;

public interface ThirdPartyTradeGateway {

    boolean supports(PayChannelEnum channelEnum);

    ChannelTradeQueryResultDO queryTrade(PayChannelAudit outAudit);
}
