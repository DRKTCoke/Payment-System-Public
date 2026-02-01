package com.xiaodada.pay.service.pay;


import com.xiaodada.pay.intf.DO.PayChannelDO;
import com.xiaodada.pay.intf.pay.PayStrategy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service("weixinH5Strategy")
@Slf4j
public class WeixinH5Strategy implements PayStrategy {


    @Override
    public String pay(PayChannelDO channelDO) {
        // 1 入库
        // 2 签名  验签
        // 3 返回url
        return null;
    }
}
