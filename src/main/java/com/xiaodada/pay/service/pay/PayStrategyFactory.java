package com.xiaodada.pay.service.pay;

import com.xiaodada.pay.intf.enums.PayChannelEnum;
import com.xiaodada.pay.intf.enums.PayMethodEnum;
import com.xiaodada.pay.intf.pay.PayStrategy;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PayStrategyFactory {

    private final List<PayStrategy> payStrategies;

    public PayStrategyFactory(List<PayStrategy> payStrategies) {
        this.payStrategies = payStrategies;
    }

    public PayStrategy getStrategy(PayChannelEnum channelEnum, PayMethodEnum methodEnum){
        if (channelEnum == null || methodEnum == null) {
            return null;
        }
        for (PayStrategy payStrategy : payStrategies) {
            if (payStrategy.supports(channelEnum, methodEnum)) {
                return payStrategy;
            }
        }
        return null;
    }

}
