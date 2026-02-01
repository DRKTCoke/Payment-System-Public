package com.xiaodada.pay.service.pay;

import com.alipay.api.AlipayClient;
import com.alipay.api.DefaultAlipayClient;
import com.alipay.api.request.AlipayTradePagePayRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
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

    private static final String GATEWAY = "https://openapi-sandbox.dl.alipaydev.com/gateway.do";
    private static final String FORMAT = "json";
    private static final String CHARSET = "UTF-8";
    private static final String SIGN_TYPE = "RSA2";

    // 下面三项你从沙箱应用页拿
    private static final String APP_ID = "9021000159608703"; // 你的沙箱APPID
    private static final String MERCHANT_PRIVATE_KEY = "MIIEvAIBADANBgkqhkiG9w0BAQEFAASCBKYwggSiAgEAAoIBAQCYfhMeqp6VxH6Yw6Abg9XNAx2Ud4B3pU9a0ldb8fcolP9OHTgQcvhXH2l4lZXl8Wefai0og4i2egeS29DTIU8Mky8On2h0/nHOtUcBuPaNRI3ko4M0/mikmdKcEnYdO6F0p/tCVzNfV9bA5Dpd+k7Yd5yfwpaIHRrTgaQeuCYORNve9HfLyPKMFgNTsylw9e999F7d+NMO7VqmufacqtRSq8gbAds8PPk67ol2bX3xZYbunDASSULZ6hHFB+M+zsGNugCCWXWhw/AtxdjPNTk5hgTAktlngfswtyzXXtvtGNrqqeot/B9rwGwq2wIYGu+njZeYWz7Km0/Kia1fFpOVAgMBAAECggEAEOW3fKhvVi0l0gurTCE5qbP0rSToyVk6B9hS8c9IEekguSknszrqJc1HRKNertInJ1T+mASrO30eJbnR0/NW7Q/KIRas3nnrZnpT2e8C8vhruLAds9uVANhCrCSnjemzpFeQ0fMTsDbthwZDKXK5Fed7JYDMaVzAQjuVUgoZvW7bYV8abffRB2z5KQcGOAz3tqd8Oja7Eg6YaqHv2ZaS5sNhKf2V7PVddmJ2sdYcFxRVi+4UAvLYmBRv0JxHihksCVTSd0dZcRAMyAQdq3FyUQM9aCdYnPzSoyYyrEa3dyu2sG/Iu+m050o9hmrzLS28feFKlovM2HcRqKPJhsTPaQKBgQDtJi5XFQTLx67spgIGOr4g6gAP/ba0amH2MNYGZO++CPg0eEMvS7V1/MsE5oA/EiVsFucRUTgnYVtr+Tiw8clBjp9486LqrZu7TYNsA6cLQ/xwnkOu8B/2GY3TxwodZBv2Ycx+g4F2yOiSpsNfDSYiEulXm+ee+lER4HV5Ajzt5wKBgQCknTCYiG+5FvZ5Gh7eSp9Qq9AbxW7YLnZLh4EBFbuiQv5iTh0UVjialp+1MwtshEkJazcPoU9O1fBMpGTxEkQ+aPhpqQR+q+iMBEFg5T//w0ihMtnkBWXXH3OYSgZaWlfZCYSdYcYjxX2ldfmLxZ5gdDeoRGwsG3NFU9q86MnrIwKBgBoolQH8Coxj2VK3OQ/w2NoOlbUt2kJqXaXnWyRXa+59VMuM3HRSGJEMMmS2/Dx4xvH2UMSjPdtyLMBrPCqgcP+vOL4Bud3DCqONeEqo2Hswo57Uhki8qfnedbt/gAkf6smxnfnyjYxJuwW6KWDJtYQaq+yDAPiTSe/731lautfPAoGAVs1EmMopD5KaOVWavWDgDWvr+xjq0Df/zOgREH9jR7bH6RKDpvuoMWwHn0bhWUGQOdU9XZKT/WA2rFNrnusg7T/w7dZgNmNz5pE/4FZCnx1cqRPlbaWjBALjs4QlQXOuKxYnxc2O68Hx9VP2WMvGLdpalvItkDyRVhdXmpGuF70CgYA/WnMkgob7m2SG7UtYUHjWDUtmpxoPx65MU9ToJHwbUcsQbznSuCbj+R/JvKHjzNTTLhI+htC5VF396qxjhxtlJLKgvLI6X3iS+hbrsGU/L0T3xrAM07pD9BDWWzLTG2Gq8igfLG4DTznclyWiFESe7IZlaY3tRbY6ReH5BmXrYA=="; // -----BEGIN PRIVATE KEY-----...
    private static final String ALIPAY_PUBLIC_KEY = "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA2E7yODsOubMzfwGF+ZlMR83+pmp58EF2WkchFXiXnfFEZhXn+lpaJjXJt1IKPJtbQZWN+pZ/rTSuOWKGerXjV0xZ+zmpw1ytBklIQBtQ4OY1zcUH4+8LOVr4A5wiZO9ZxRzUGKbq0WK4uijUgvstk9Z4MerKG6JcZdgSCr5xoXUR+Q3Hmg4XOXvuAZDNicTCDAXteXvsm2B4txkonptlLGOhV06U698dfxRJ3WV8S9Jg1CdDAZoOs4Pv6NzKdMmGtlLxsIp87kqsy42QTCIvUwyQfSSrsEarhB+rHw1ECYz2Z1zrinnS4oudVfvUIy3TwtbeXGERX6NJv5VGJyR5JwIDAQAB"; // MIIBIjANBgkq...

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
        channelAudit.setPartnerId(APP_ID); // 你表里有就随便存个appId，别再存partner了

        payChannelService.insert(channelAudit);

        // 3) 组装 OpenAPI PagePay 请求（SDK 负责签名）
        String base = "https://natalie-creatable-sheron.ngrok-free.dev";
        String notifyUrl = base + "/pay/notify/alipay";
        //String returnUrl = base + "/pay/order/success/" + channelAudit.getOrderId();
        String returnUrl = "http://127.0.0.1:8080/pay/order/success/" + channelAudit.getOrderId();


        BigDecimal amount = channelAudit.getPayAmount().setScale(2, BigDecimal.ROUND_HALF_UP);

        try {
            AlipayClient client = new DefaultAlipayClient(
                    GATEWAY,
                    APP_ID,
                    MERCHANT_PRIVATE_KEY,
                    FORMAT,
                    CHARSET,
                    ALIPAY_PUBLIC_KEY,
                    SIGN_TYPE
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
