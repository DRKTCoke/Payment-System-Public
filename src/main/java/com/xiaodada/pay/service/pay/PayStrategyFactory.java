package com.xiaodada.pay.service.pay;

import com.xiaodada.pay.intf.enums.PayChannelEnum;
import com.xiaodada.pay.intf.enums.PayMethodEnum;
import com.xiaodada.pay.intf.pay.PayStrategy;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.BeanFactoryAware;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class PayStrategyFactory implements BeanFactoryAware {

    private static final Map<String, String> STRATEGY_BEAN_MAP = new HashMap<>();
    static {
        STRATEGY_BEAN_MAP.put(PayChannelEnum.Alipay.name() + ":" + PayMethodEnum.PagePay.name(), "alipayPagePayStrategy");
        STRATEGY_BEAN_MAP.put(PayChannelEnum.WeiXin.name() + ":" + PayMethodEnum.ScanCodePay.name(), "weixinH5Strategy");
    }

    private BeanFactory beanFactory;

    @Override
    public void setBeanFactory(BeanFactory beanFactory) throws BeansException {
        this.beanFactory = beanFactory;
    }


    public PayStrategy getStrategy(PayChannelEnum channelEnum, PayMethodEnum methodEnum){
        if (channelEnum == null || methodEnum == null) {
            return null;
        }
        String key = channelEnum.name() + ":" + methodEnum.name();
        String beanName = STRATEGY_BEAN_MAP.get(key);
        if (beanName == null) {
            return null;
        }
        return (PayStrategy) beanFactory.getBean(beanName);
    }

}
