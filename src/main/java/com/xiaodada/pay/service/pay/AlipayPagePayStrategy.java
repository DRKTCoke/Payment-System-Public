package com.xiaodada.pay.service.pay;

import com.alipay.api.AlipayClient;
import com.alipay.api.DefaultAlipayClient;
import com.alipay.api.request.AlipayTradePagePayRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaodada.pay.config.AlipayProperties;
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
import java.math.BigDecimal;
import java.time.Duration;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Service("alipayPagePayStrategy")
@Slf4j
public class AlipayPagePayStrategy implements PayStrategy {

    @Resource
    private PayChannelService payChannelService;
    @Resource
    private AlipayProperties alipayProperties;

    private static final String FORMAT = "json";
    private static final long REUSE_WINDOW_MILLIS = Duration.ofMinutes(15).toMillis();

    private final ObjectMapper om = new ObjectMapper();

    @Override
    public boolean supports(PayChannelEnum channelEnum, PayMethodEnum methodEnum) {
        return PayChannelEnum.Alipay == channelEnum && PayMethodEnum.PagePay == methodEnum;
    }

    @Override
    public String pay(PayChannelDO channelDO) {
        log.info("alipay Page pay (sandbox/openapi)");

        try {
            String expireCheckError = validateExpireAt(channelDO.getExpireAt());
            if (expireCheckError != null) {
                return "ERROR:" + expireCheckError;
            }

            PayChannelAudit latestOut = payChannelService.loadLatestOutByOrderChannelMethod(
                    channelDO.getUserId(), channelDO.getOrderId(), channelDO.getPayChannel(), channelDO.getPayMethod()
            );
            if (latestOut != null && latestOut.getAddTime() != null) {
                long diff = System.currentTimeMillis() - latestOut.getAddTime().getTime();
                PayChannelAudit asyncIn = payChannelService.loadByTradeNoAndSource(latestOut.getTradeNo(), PaySourceEnum.AsynIn);
                if (diff >= 0 && diff <= REUSE_WINDOW_MILLIS && asyncIn == null) {
                    log.info("reuse tradeNo for re-pay click, tradeNo={}, orderId={}, diffMs={}",
                            latestOut.getTradeNo(), channelDO.getOrderId(), diff);
                    return buildPagePayForm(latestOut.getTradeNo(), latestOut.getPayAmount(), channelDO.getOrderId(), channelDO.getExpireAt());
                }
            }

            DateFormat df = new SimpleDateFormat("yyyyMMddHHmmss");
            String tradeNO = df.format(new Date()) + PayChannelEnum.Alipay.getId() + channelDO.getOrderId() + channelDO.getAmount();

            PayChannelAudit channelAudit = new PayChannelAudit();
            channelAudit.setUserId(channelDO.getUserId());
            channelAudit.setOrderId(channelDO.getOrderId());
            channelAudit.setPayChannel(channelDO.getPayChannel());
            channelAudit.setPayMethod(channelDO.getPayMethod());
            channelAudit.setPayAmount(channelDO.getAmount());
            channelAudit.setEngineId(channelDO.getUnipayId());
            channelAudit.setStatus(1);
            channelAudit.setSource(PaySourceEnum.Out.getId());
            channelAudit.setTradeNo(tradeNO);
            channelAudit.setOutTradeNo("");
            channelAudit.setMsg("success");
            channelAudit.setUserIp("127.0.0.1");
            channelAudit.setPartnerId(alipayProperties.getAppId());
            payChannelService.insert(channelAudit);

            return buildPagePayForm(tradeNO, channelAudit.getPayAmount(), channelAudit.getOrderId(), channelDO.getExpireAt());
        } catch (Exception e) {
            log.error("fail to create alipay page pay", e);
            return null;
        }
    }

    private String buildPagePayForm(String tradeNo, BigDecimal payAmount, int orderId, Long expireAt) throws Exception {
        String notifyUrl = alipayProperties.getNotifyBaseUrl() + "/pay/notify/alipay";
        String returnUrl = alipayProperties.getReturnBaseUrl() + "/pay/order/success/" + orderId;
        BigDecimal amount = payAmount.setScale(2, BigDecimal.ROUND_HALF_UP);

        AlipayClient client = new DefaultAlipayClient(
                alipayProperties.getGateway(),
                alipayProperties.getAppId(),
                alipayProperties.getMerchantPrivateKey(),
                FORMAT,
                alipayProperties.getCharset(),
                alipayProperties.getAlipayPublicKey(),
                alipayProperties.getSignType()
        );

        AlipayTradePagePayRequest req = new AlipayTradePagePayRequest();
        req.setNotifyUrl(notifyUrl);
        req.setReturnUrl(returnUrl);

        Map<String, Object> biz = new HashMap<>();
        biz.put("out_trade_no", tradeNo);
        biz.put("total_amount", amount.toPlainString());
        biz.put("subject", "订单编号:" + orderId);
        biz.put("product_code", "FAST_INSTANT_TRADE_PAY");
        String timeoutExpress = buildTimeoutExpress(expireAt);
        if (timeoutExpress != null) {
            biz.put("timeout_express", timeoutExpress);
        }
        req.setBizContent(new ObjectMapper().writeValueAsString(biz));

        return client.pageExecute(req).getBody();
    }

    private String buildTimeoutExpress(Long expireAt) {
        if (expireAt == null) {
            return null;
        }
        long remainMillis = expireAt - System.currentTimeMillis();
        if (remainMillis <= 0) {
            return null;
        }
        long remainMinutes = (remainMillis + 60_000L - 1) / 60_000L;
        return Math.max(1L, remainMinutes) + "m";
    }

    private String validateExpireAt(Long expireAt) {
        if (expireAt == null) {
            log.warn("alipay pay missing expireAt");
            return "支付请求缺少失效时间";
        }
        if (expireAt <= System.currentTimeMillis()) {
            log.warn("alipay pay expired, expireAt={}", expireAt);
            return "订单已过期，请重新下单";
        }
        return null;
    }
}
