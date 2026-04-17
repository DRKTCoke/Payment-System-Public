package com.xiaodada.pay.service.pay;

import com.xiaodada.pay.config.WeixinPayProperties;
import com.xiaodada.pay.intf.DO.PayChannelDO;
import com.xiaodada.pay.intf.entity.PayChannelAudit;
import com.xiaodada.pay.intf.enums.PayChannelEnum;
import com.xiaodada.pay.intf.enums.PayMethodEnum;
import com.xiaodada.pay.intf.enums.PaySourceEnum;
import com.xiaodada.pay.intf.pay.PayChannelService;
import com.xiaodada.pay.intf.pay.PayStrategy;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;

@Service("weixinH5Strategy")
@Slf4j
public class WeixinH5Strategy implements PayStrategy {

    @Resource
    private PayChannelService payChannelService;
    @Resource
    private WeixinPayProperties weixinPayProperties;

    @Override
    public boolean supports(PayChannelEnum channelEnum, PayMethodEnum methodEnum) {
        return PayChannelEnum.WeiXin == channelEnum
                && (PayMethodEnum.AccountPay == methodEnum || PayMethodEnum.PagePay == methodEnum);
    }

    @Override
    public String pay(PayChannelDO channelDO) {
        try {
            PayChannelAudit latestOut = payChannelService.loadLatestOutByOrderChannelMethod(
                    channelDO.getUserId(), channelDO.getOrderId(), channelDO.getPayChannel(), channelDO.getPayMethod()
            );
            if (latestOut != null) {
                PayChannelAudit asyncIn = payChannelService.loadByTradeNoAndSource(latestOut.getTradeNo(), PaySourceEnum.AsynIn);
                if (asyncIn == null) {
                    String reuseUrl = buildMockCashierUrl(latestOut.getTradeNo(), channelDO.getOrderId());
                    log.info("reuse weixin mock pay page, tradeNo={}, orderId={}", latestOut.getTradeNo(), channelDO.getOrderId());
                    return reuseUrl;
                }
            }

            String tradeNo = buildTradeNo(channelDO);
            String mockUrl = buildMockCashierUrl(tradeNo, channelDO.getOrderId());

            PayChannelAudit channelAudit = new PayChannelAudit();
            channelAudit.setUserId(channelDO.getUserId());
            channelAudit.setOrderId(channelDO.getOrderId());
            channelAudit.setPayChannel(channelDO.getPayChannel());
            channelAudit.setPayMethod(channelDO.getPayMethod());
            channelAudit.setPayAmount(channelDO.getAmount());
            channelAudit.setEngineId(channelDO.getUnipayId());
            channelAudit.setStatus(1);
            channelAudit.setSource(PaySourceEnum.Out.getId());
            channelAudit.setTradeNo(tradeNo);
            channelAudit.setOutTradeNo("");
            channelAudit.setMsg("success");
            channelAudit.setUserIp(StringUtils.defaultIfEmpty(channelDO.getUserIp(), "127.0.0.1"));
            channelAudit.setPartnerId(StringUtils.defaultIfEmpty(weixinPayProperties.getMerchantId(), "weixin-mock"));
            payChannelService.insert(channelAudit);

            log.info("weixin mock pay created, orderId={}, engineId={}, tradeNo={}, mockUrl={}",
                    channelDO.getOrderId(), channelDO.getUnipayId(), tradeNo, mockUrl);
            return mockUrl;
        } catch (Exception e) {
            log.error("weixin mock pay failed, orderId={}", channelDO.getOrderId(), e);
            String message = StringUtils.defaultIfEmpty(e.getMessage(), e.getClass().getSimpleName());
            return "ERROR:" + message;
        }
    }

    private String buildMockCashierUrl(String tradeNo, int orderId) {
        return String.format("/pay/channel/mock/weixin?tradeNo=%s&orderId=%d", tradeNo, orderId);
    }

    private String buildTradeNo(PayChannelDO channelDO) {
        DateFormat df = new SimpleDateFormat("yyyyMMddHHmmss");
        String amountPart = channelDO.getAmount().stripTrailingZeros().toPlainString().replace(".", "");
        return df.format(new Date())
                + PayChannelEnum.WeiXin.getId()
                + channelDO.getOrderId()
                + amountPart
                + "M";
    }
}
