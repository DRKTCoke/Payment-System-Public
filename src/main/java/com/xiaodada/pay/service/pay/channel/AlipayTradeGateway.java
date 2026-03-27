package com.xiaodada.pay.service.pay.channel;

import com.alipay.api.AlipayClient;
import com.alipay.api.DefaultAlipayClient;
import com.alipay.api.request.AlipayTradeQueryRequest;
import com.alipay.api.response.AlipayTradeQueryResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaodada.pay.config.AlipayProperties;
import com.xiaodada.pay.intf.DO.ChannelTradeQueryResultDO;
import com.xiaodada.pay.intf.entity.PayChannelAudit;
import com.xiaodada.pay.intf.enums.PayChannelEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.Map;

@Component
@Slf4j
public class AlipayTradeGateway implements ThirdPartyTradeGateway {

    private static final String FORMAT = "json";

    @Resource
    private AlipayProperties alipayProperties;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public boolean supports(PayChannelEnum channelEnum) {
        return PayChannelEnum.Alipay == channelEnum;
    }

    @Override
    public ChannelTradeQueryResultDO queryTrade(PayChannelAudit outAudit) {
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

            AlipayTradeQueryRequest request = new AlipayTradeQueryRequest();
            Map<String, Object> biz = new HashMap<String, Object>();
            biz.put("out_trade_no", outAudit.getTradeNo());
            request.setBizContent(objectMapper.writeValueAsString(biz));

            AlipayTradeQueryResponse response = client.execute(request);
            return toResult(response, outAudit.getTradeNo());
        } catch (Exception e) {
            log.error("alipay query failed, tradeNo={}", outAudit.getTradeNo(), e);
            return ChannelTradeQueryResultDO.fail("alipay query exception: " + e.getMessage());
        }
    }

    private ChannelTradeQueryResultDO toResult(AlipayTradeQueryResponse response, String merchantTradeNo) {
        ChannelTradeQueryResultDO result = new ChannelTradeQueryResultDO();
        result.setMerchantTradeNo(merchantTradeNo);

        if (response == null) {
            result.setQuerySuccess(false);
            result.setTradeStatus(ChannelTradeQueryResultDO.ChannelTradeStatus.UNKNOWN);
            result.setMessage("alipay response is null");
            return result;
        }

        result.setQuerySuccess(response.isSuccess());
        result.setRawStatus(response.getTradeStatus());
        result.setChannelTradeNo(response.getTradeNo());
        result.setMessage(response.isSuccess() ? response.getMsg() : response.getSubMsg());

        if (!response.isSuccess()) {
            result.setTradeStatus(ChannelTradeQueryResultDO.ChannelTradeStatus.UNKNOWN);
            return result;
        }

        String tradeStatus = response.getTradeStatus();
        if ("TRADE_SUCCESS".equalsIgnoreCase(tradeStatus) || "TRADE_FINISHED".equalsIgnoreCase(tradeStatus)) {
            result.setTradeStatus(ChannelTradeQueryResultDO.ChannelTradeStatus.SUCCESS);
        } else if ("WAIT_BUYER_PAY".equalsIgnoreCase(tradeStatus)) {
            result.setTradeStatus(ChannelTradeQueryResultDO.ChannelTradeStatus.WAITING);
        } else if ("TRADE_CLOSED".equalsIgnoreCase(tradeStatus)) {
            result.setTradeStatus(ChannelTradeQueryResultDO.ChannelTradeStatus.CLOSED);
        } else {
            result.setTradeStatus(ChannelTradeQueryResultDO.ChannelTradeStatus.UNKNOWN);
        }
        return result;
    }
}
