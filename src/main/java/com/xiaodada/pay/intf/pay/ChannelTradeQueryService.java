package com.xiaodada.pay.intf.pay;

import com.xiaodada.pay.intf.DO.ChannelTradeQueryResultDO;
import com.xiaodada.pay.intf.entity.PayChannelAudit;

public interface ChannelTradeQueryService {

    ChannelTradeQueryResultDO queryByOutAudit(PayChannelAudit outAudit);
}
