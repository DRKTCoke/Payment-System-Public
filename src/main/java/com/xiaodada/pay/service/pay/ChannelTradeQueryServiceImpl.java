package com.xiaodada.pay.service.pay;

import com.xiaodada.pay.intf.DO.ChannelTradeQueryResultDO;
import com.xiaodada.pay.intf.entity.PayChannelAudit;
import com.xiaodada.pay.intf.enums.PayChannelEnum;
import com.xiaodada.pay.intf.pay.ChannelTradeQueryService;
import com.xiaodada.pay.service.pay.channel.ThirdPartyTradeGateway;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

@Service
@Slf4j
public class ChannelTradeQueryServiceImpl implements ChannelTradeQueryService {

    @Resource
    private List<ThirdPartyTradeGateway> gateways;

    @Override
    public ChannelTradeQueryResultDO queryByOutAudit(PayChannelAudit outAudit) {
        if (outAudit == null) {
            return ChannelTradeQueryResultDO.fail("out audit is null");
        }
        PayChannelEnum channelEnum = PayChannelEnum.getById(outAudit.getPayChannel());
        if (channelEnum == null) {
            return ChannelTradeQueryResultDO.fail("unsupported channel id: " + outAudit.getPayChannel());
        }
        for (ThirdPartyTradeGateway gateway : gateways) {
            if (gateway.supports(channelEnum)) {
                return gateway.queryTrade(outAudit);
            }
        }
        log.warn("no gateway found for channel={}, tradeNo={}", channelEnum, outAudit.getTradeNo());
        return ChannelTradeQueryResultDO.fail("no gateway for channel: " + channelEnum.name());
    }
}
