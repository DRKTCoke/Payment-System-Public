package com.xiaodada.pay.service.pay;

import com.xiaodada.pay.intf.enums.PayChannelEnum;
import com.xiaodada.pay.intf.enums.PayMethodEnum;
import com.xiaodada.pay.intf.pay.PayStrategy;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.BeanFactoryAware;
import org.springframework.stereotype.Service;

@Service
public class PayStrategyFactory implements BeanFactoryAware {

    private BeanFactory beanFactory;

    @Override
    public void setBeanFactory(BeanFactory beanFactory) throws BeansException {
        this.beanFactory = beanFactory;
    }


    public PayStrategy getStrategy(PayChannelEnum channelEnum, PayMethodEnum methodEnum){
        if(channelEnum == PayChannelEnum.Alipay && methodEnum == PayMethodEnum.PagePay){
            return (AlipayPagePayStrategy) beanFactory.getBean("alipayPagePayStrategy");
        }

        if(channelEnum == PayChannelEnum.WeiXin && methodEnum == PayMethodEnum.ScanCodePay){
            return (WeixinH5Strategy) beanFactory.getBean("weixinH5Strategy");
        }

        return  null;
    }

}
