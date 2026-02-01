package com.xiaodada.pay.service.pay;

import com.alipay.api.AlipayClient;
import com.alipay.api.DefaultAlipayClient;
import com.alipay.api.request.AlipayTradePagePayRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaodada.pay.config.AlipayProperties;
import com.xiaodada.pay.intf.DO.PayChannelDO;
import com.xiaodada.pay.intf.entity.PayChannelAudit;
import com.xiaodada.pay.intf.enums.PayChannelEnum;
import com.xiaodada.pay.intf.enums.PaySourceEnum;
import com.xiaodada.pay.intf.pay.PayChannelService;
import com.xiaodada.pay.intf.pay.PayStrategy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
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

    private final ObjectMapper om = new ObjectMapper();

    @Override
    public String pay(PayChannelDO channelDO) {
        log.info("alipay Page pay (sandbox/openapi)");

        // 1) 生成 tradeNo（别太长，别把金额拼进去，坑多）
        DateFormat df = new SimpleDateFormat("yyyyMMddHHmmss");
        String tradeNO = df.format(new Date()) + PayChannelEnum.Alipay.getId() + channelDO.getOrderId() + channelDO.getAmount();

        // 2) 入库 audit（你原来的逻辑保留）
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
        channelAudit.setPartnerId(alipayProperties.getAppId()); // 你表里有就随便存个appId，别再存partner了

        payChannelService.insert(channelAudit);

        // 3) 组装 OpenAPI PagePay 请求（SDK 负责签名）
        String notifyUrl = alipayProperties.getNotifyBaseUrl() + "/pay/notify/alipay";
        //String returnUrl = base + "/pay/order/success/" + channelAudit.getOrderId();
        String returnUrl = alipayProperties.getReturnBaseUrl() + "/pay/order/success/" + channelAudit.getOrderId();


        BigDecimal amount = channelAudit.getPayAmount().setScale(2, BigDecimal.ROUND_HALF_UP);

        try {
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

            // biz_content
            Map<String, Object> biz = new HashMap<>();
            biz.put("out_trade_no", tradeNO);
            biz.put("total_amount", amount.toPlainString());
            biz.put("subject", "订单编号:" + channelAudit.getOrderId());
            biz.put("product_code", "FAST_INSTANT_TRADE_PAY");
            req.setBizContent(new ObjectMapper().writeValueAsString(biz));

//            // ✅ 关键：用 sdkExecute 拿到 queryString
//            String queryString = client.sdkExecute(req).getBody();
//
//            // ✅ 返回 URL 给前端跳转
//            return "https://openapi.alipaydev.com/gateway.do?" + queryString;

            String formHtml = client.pageExecute(req).getBody();
            return formHtml;



        } catch (Exception e) {
            log.error("fail to create alipay page pay", e);
            return null;
        }
    }
}
