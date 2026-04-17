package com.xiaodada.pay.service.pay.channel;

import com.xiaodada.pay.intf.DO.ChannelTradeQueryResultDO;
import com.xiaodada.pay.intf.entity.PayChannelAudit;
import com.xiaodada.pay.intf.entity.PayOrder;
import com.xiaodada.pay.intf.enums.ChannelTradeStatusEnum;
import com.xiaodada.pay.intf.enums.OrderStatusEnum;
import com.xiaodada.pay.intf.enums.PayChannelEnum;
import com.xiaodada.pay.intf.enums.PaySourceEnum;
import com.xiaodada.pay.intf.pay.PayChannelService;
import com.xiaodada.pay.intf.pay.PayOrderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

@Component
@Slf4j
public class WeixinTradeGateway implements ThirdPartyTradeGateway {

    @Resource
    private PayChannelService payChannelService;
    @Resource
    private PayOrderService payOrderService;

    @Override
    public boolean supports(PayChannelEnum channelEnum) {
        return PayChannelEnum.WeiXin == channelEnum;
    }

    @Override
    public ChannelTradeQueryResultDO queryTrade(PayChannelAudit outAudit) {
        if (outAudit == null) {
            return ChannelTradeQueryResultDO.fail("weixin mock out audit is null");
        }

        ChannelTradeQueryResultDO result = new ChannelTradeQueryResultDO();
        result.setMerchantTradeNo(outAudit.getTradeNo());
        result.setChannelTradeNo(outAudit.getOutTradeNo());
        result.setQuerySuccess(true);
        result.setRawStatus("MOCK");

        PayChannelAudit asyncIn = payChannelService.loadByTradeNoAndSource(outAudit.getTradeNo(), PaySourceEnum.AsynIn);
        if (asyncIn != null) {
            result.setTradeStatus(ChannelTradeStatusEnum.SUCCESS);
            result.setMessage("weixin mock async success found");
            return result;
        }

        PayOrder order = payOrderService.loadById(outAudit.getOrderId());
        if (order != null && order.getStatus() == OrderStatusEnum.Cancelled.getId()) {
            result.setTradeStatus(ChannelTradeStatusEnum.CLOSED);
            result.setMessage("weixin mock order already cancelled");
            return result;
        }

        result.setTradeStatus(ChannelTradeStatusEnum.WAITING);
        result.setMessage("weixin mock order waiting for user confirm");
        return result;
    }
}
