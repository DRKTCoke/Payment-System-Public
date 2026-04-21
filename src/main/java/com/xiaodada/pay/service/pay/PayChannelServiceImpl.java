package com.xiaodada.pay.service.pay;


import com.xiaodada.pay.intf.entity.PayChannelAudit;
import com.xiaodada.pay.intf.enums.PaySourceEnum;
import com.xiaodada.pay.intf.mapper.PayChannelMapper;
import com.xiaodada.pay.intf.pay.PayChannelService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

@Service
public class PayChannelServiceImpl implements PayChannelService {
    private static final Logger log =  LoggerFactory.getLogger(PayChannelServiceImpl.class);

    @Resource
    private PayChannelMapper payChannelMapper;



    @Override
    public PayChannelAudit loadById(int id) {
        return payChannelMapper.loadById(id);
    }

    @Override
    public int insert( PayChannelAudit payChannelAudit) {
        return payChannelMapper.insert(payChannelAudit);
    }

    @Override
    public PayChannelAudit loadByTradeNoAndSource(String tradeNo, PaySourceEnum paySourceEnum) {
        return payChannelMapper.loadByTradeNoAndSource(tradeNo , paySourceEnum.getId());
    }

    @Override
    public PayChannelAudit loadLatestOutByOrderChannelMethod(int userId, int orderId, int payChannel, int payMethod) {
        return payChannelMapper.loadLatestOutByOrderChannelMethod(userId, orderId, payChannel, payMethod, PaySourceEnum.Out.getId());
    }

    @Override
    public PayChannelAudit loadLatestOutByOrderId(int orderId) {
        return payChannelMapper.loadLatestByOrderAndSource(orderId, PaySourceEnum.Out.getId());
    }

    @Override
    public java.util.List<PayChannelAudit> listOutByOrderId(int orderId) {
        return payChannelMapper.listByOrderAndSource(orderId, PaySourceEnum.Out.getId());
    }

    @Override
    public PayChannelAudit loadLatestSuccessOutByOrderId(int orderId) {
        return payChannelMapper.loadLatestSuccessOutByOrderId(
                orderId,
                PaySourceEnum.Out.getId(),
                PaySourceEnum.AsynIn.getId());
    }

    @Override
    public PayChannelAudit loadAsyncInByEngineOrderChannelMethod(int engineId, int orderId, int payChannel, int payMethod) {
        return payChannelMapper.loadAsyncInByEngineOrderChannelMethod(
                engineId, orderId, payChannel, payMethod, PaySourceEnum.AsynIn.getId());
    }

    @Override
    public java.util.List<PayChannelAudit> listBySourceAndUpdateTime(PaySourceEnum paySourceEnum,
                                                                     java.util.Date start,
                                                                     java.util.Date end) {
        return payChannelMapper.listBySourceAndUpdateTime(paySourceEnum.getId(), start, end);
    }

    @Override
    public boolean existsAsyncSuccessEvidenceByOrderId(int orderId) {
        return payChannelMapper.existsAsyncSuccessEvidenceByOrderId(
                orderId,
                PaySourceEnum.Out.getId(),
                PaySourceEnum.AsynIn.getId());
    }

}
