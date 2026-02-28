package com.xiaodada.pay.service.pay;


import com.xiaodada.pay.intf.DO.PayChannelDO;
import com.xiaodada.pay.intf.entity.PayChannelAudit;
import com.xiaodada.pay.intf.enums.PayChannelEnum;
import com.xiaodada.pay.intf.enums.PayMethodEnum;
import com.xiaodada.pay.intf.enums.PaySourceEnum;
import com.xiaodada.pay.intf.pay.PayChannelService;
import com.xiaodada.pay.intf.pay.PayStrategy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;

@Service("weixinH5Strategy")
@Slf4j
public class WeixinH5Strategy implements PayStrategy {

    @Resource
    private PayChannelService payChannelService;

    @Override
    public boolean supports(PayChannelEnum channelEnum, PayMethodEnum methodEnum) {
        return PayChannelEnum.WeiXin == channelEnum
                && (PayMethodEnum.ScanCodePay == methodEnum || PayMethodEnum.PagePay == methodEnum);
    }

    @Override
    public String pay(PayChannelDO channelDO) {
        // 最小可用实现：先落渠道Out审计，便于联调观察链路；后续再替换为真实微信下单。
        DateFormat df = new SimpleDateFormat("yyyyMMddHHmmss");
        String tradeNO = df.format(new Date()) + PayChannelEnum.WeiXin.getId() + channelDO.getOrderId() + channelDO.getAmount();

        PayChannelAudit channelAudit = new PayChannelAudit();
        channelAudit.setUserId(channelDO.getUserId());
        channelAudit.setOrderId(channelDO.getOrderId());
        channelAudit.setPayChannel(channelDO.getPayChannel());
        channelAudit.setPayMethod(channelDO.getPayMethod());
        channelAudit.setPayAmount(channelDO.getAmount());
        channelAudit.setEngineId(channelDO.getUnipayId());
        channelAudit.setStatus(0);
        channelAudit.setSource(PaySourceEnum.Out.getId());
        channelAudit.setTradeNo(tradeNO);
        channelAudit.setOutTradeNo("");
        channelAudit.setMsg("weixin mock pay request accepted");
        channelAudit.setUserIp("127.0.0.1");
        channelAudit.setPartnerId("weixin-mock");
        payChannelService.insert(channelAudit);

        String mockUrl = String.format("/pay/channel/mock/weixin?tradeNo=%s&orderId=%d",
                tradeNO, channelDO.getOrderId());
        log.info("weixin mock pay created, orderId={}, engineId={}, tradeNo={}, mockUrl={}",
                channelDO.getOrderId(), channelDO.getUnipayId(), tradeNO, mockUrl);
        return mockUrl;
    }
}
