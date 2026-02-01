package com.xiaodada.pay.intf.pay;

import com.xiaodada.pay.intf.DO.PayChannelDO;

public interface PayStrategy {

    String pay(PayChannelDO channelDO);

}
