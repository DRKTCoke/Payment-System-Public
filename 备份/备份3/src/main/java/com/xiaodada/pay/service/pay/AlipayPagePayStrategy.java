package com.xiaodada.pay.service.pay;


import com.xiaodada.pay.intf.DO.PayChannelDO;
import com.xiaodada.pay.intf.entity.PayChannelAudit;
import com.xiaodada.pay.intf.entity.PayOrder;
import com.xiaodada.pay.intf.enums.BizEnum;
import com.xiaodada.pay.intf.enums.PayChannelEnum;
import com.xiaodada.pay.intf.enums.PaySourceEnum;
import com.xiaodada.pay.intf.mapper.PayOrderMapper;
import com.xiaodada.pay.intf.pay.PayChannelService;
import com.xiaodada.pay.intf.pay.PayOrderService;
import com.xiaodada.pay.intf.pay.PayStrategy;
import com.xiaodada.pay.intf.utils.ParameterUtil;
import com.xiaodada.pay.intf.utils.security.MD5Signature;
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

    @Override
    public String pay(PayChannelDO channelDO) {
        // 1 入库
        log.info("alipay Page pay");
        //1 入库， tradeNo , ->
        //1 tradeNo, 入库
        PayChannelAudit channelAudit = new PayChannelAudit();
        channelAudit.setUserId(channelDO.getUserId());
        channelAudit.setOrderId(channelDO.getOrderId());
        channelAudit.setPayChannel(channelDO.getPayChannel());
        channelAudit.setPayMethod(channelDO.getPayMethod());
        channelAudit.setPayAmount(channelDO.getAmount());
        channelAudit.setEngineId(channelDO.getUnipayId());
        channelAudit.setStatus(1);
        channelAudit.setSource(PaySourceEnum.Out.getId());

        DateFormat dateFormat=new SimpleDateFormat("yyyyMMddHHmmss");
        //渠道域 -》1 三个方向的交易是正常， 2 对外网关，出现问题，快速的定位出了
        String tradeNO = dateFormat.format(new Date()) + PayChannelEnum.Alipay.getId() + channelDO.getOrderId() + channelDO.getAmount();

        log.info("tradeno =:" + tradeNO);

        channelAudit.setTradeNo(tradeNO);
        channelAudit.setOutTradeNo("");
        channelAudit.setMsg("success");
        channelAudit.setUserIp("127.0.0.1");
        channelAudit.setPartnerId("123456");

        payChannelService.insert(channelAudit);

        // 2 签名  验签
        // 3 返回url
        Map<String,String> params = generateParams(tradeNO, channelAudit.getOrderId(), channelAudit.getPayAmount(), "https://www.naoffer.com" + "/pay/alipay/notify", "https://www.naoffer.com/pay/order/success/"+channelAudit.getOrderId());

        try{
            String paramsStr = ParameterUtil.mapToUrl(params, false);
            log.info("alipay info =:" + paramsStr);
            return "https://mapi.alipay.com/gateway.do?" + paramsStr;
        }catch (Exception e){
            log.error("fail to gen request params", e);
            return null;
        }
    }

    public Map<String,String> generateParams(String tradeNo, int orderId, BigDecimal amount, String notifyURL, String returnURL){
        Map<String,String> params=new HashMap<String,String>();
        params.put("service","create_direct_pay_by_user");
        params.put("partner","123");
        params.put("_input_charset","utf-8");
        params.put("sign_type","MD5");
        params.put("out_trade_no",tradeNo);
        params.put("subject","订单编号:" + orderId);
        params.put("payment_type","1");
        params.put("total_fee",String.valueOf(amount));
        params.put("seller_id","123");
        params.put("notify_url",notifyURL);
        params.put("return_url",returnURL);
        String unsignedData= ParameterUtil.getSignData(params);
        log.info("sign data=:" + unsignedData);
        try {
            String signedData = MD5Signature.sign(unsignedData, "lu91sskla1cujgaw9bserpm2fzx7l321");
            params.put("sign",signedData);
        } catch (Exception e) {
            return null;
        }
        return params;
    }

}
