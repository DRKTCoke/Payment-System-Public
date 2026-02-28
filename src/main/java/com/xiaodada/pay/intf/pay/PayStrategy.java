package com.xiaodada.pay.intf.pay;

import com.xiaodada.pay.intf.DO.PayChannelDO;
import com.xiaodada.pay.intf.enums.PayChannelEnum;
import com.xiaodada.pay.intf.enums.PayMethodEnum;

public interface PayStrategy {

    boolean supports(PayChannelEnum channelEnum, PayMethodEnum methodEnum);

    String pay(PayChannelDO channelDO);

}
