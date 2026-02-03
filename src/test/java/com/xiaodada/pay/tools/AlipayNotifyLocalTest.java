package com.xiaodada.pay.tools;

import com.alipay.api.internal.util.AlipaySignature;
import com.xiaodada.pay.intf.utils.HttpClientUtils;

import java.util.HashMap;
import java.util.Map;

public class AlipayNotifyLocalTest {

    public static void main(String[] args) throws Exception {
        String notifyUrl = envOrDefault("NOTIFY_URL", "http://127.0.0.1:8080/pay/notify/alipay");
        String appId = System.getenv("APP_ID");
        String tradeNo = envOrDefault("TRADE_NO", "test-trade-no");
        String outTradeNo = envOrDefault("OUT_TRADE_NO", "test-out-trade-no");
        String totalAmount = envOrDefault("TOTAL_AMOUNT", "298.00");
        String tradeStatus = envOrDefault("TRADE_STATUS", "TRADE_SUCCESS");
        String charset = envOrDefault("CHARSET", "utf-8");
        String signType = envOrDefault("SIGN_TYPE", "RSA2");
        String privateKey = System.getenv("ALIPAY_PRIVATE_KEY");

        if (privateKey == null || privateKey.trim().isEmpty()) {
            throw new IllegalArgumentException("ALIPAY_PRIVATE_KEY is required (PEM format).");
        }

        Map<String, String> params = new HashMap<>();
        params.put("charset", charset);
        params.put("out_trade_no", outTradeNo);
        params.put("trade_no", tradeNo);
        params.put("trade_status", tradeStatus);
        params.put("total_amount", totalAmount);
        params.put("sign_type", signType);
        if (appId != null && !appId.trim().isEmpty()) {
            params.put("app_id", appId);
        }

        String sign = AlipaySignature.rsaSign(params, privateKey, charset, signType);
        params.put("sign", sign);

        System.out.println("POST " + notifyUrl);
        System.out.println("sign_type=" + signType);

        String ret = HttpClientUtils.executePostHttpClient(notifyUrl, params, charset);
        System.out.println(ret);
    }

    private static String envOrDefault(String key, String defaultValue) {
        String value = System.getenv(key);
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        return value;
    }
}
