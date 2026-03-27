package com.xiaodada.pay.service.pay;

import com.xiaodada.pay.intf.DO.ChannelTradeQueryResultDO;
import com.xiaodada.pay.intf.DO.PayCallbackDO;
import com.xiaodada.pay.intf.DO.PaymentStatusQueryResultDO;
import com.xiaodada.pay.intf.entity.PayChannelAudit;
import com.xiaodada.pay.intf.entity.PayOrder;
import com.xiaodada.pay.intf.enums.OrderStatusEnum;
import com.xiaodada.pay.intf.enums.PaySourceEnum;
import com.xiaodada.pay.intf.mapper.PayOrderMapper;
import com.xiaodada.pay.intf.pay.ChannelTradeQueryService;
import com.xiaodada.pay.intf.pay.PayChannelService;
import com.xiaodada.pay.intf.pay.PayEngineService;
import com.xiaodada.pay.intf.pay.PaymentStatusQueryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

@Service
@Slf4j
public class PaymentStatusQueryServiceImpl implements PaymentStatusQueryService {

    @Resource
    private PayOrderMapper payOrderMapper;
    @Resource
    private PayChannelService payChannelService;
    @Resource
    private ChannelTradeQueryService channelTradeQueryService;
    @Resource
    private PayEngineService payEngineService;

    @Override
    public PaymentStatusQueryResultDO queryAndReconcileByOrderId(int orderId, String operator) {
        PaymentStatusQueryResultDO resultDO = new PaymentStatusQueryResultDO();
        resultDO.setOrderId(orderId);

        PayOrder order = payOrderMapper.loadById(orderId);
        if (order == null) {
            resultDO.setQueryConclusion(PaymentStatusQueryResultDO.QueryConclusion.ERROR);
            resultDO.setMessage("order not found");
            return resultDO;
        }
        fillLocalStatus(resultDO, order.getStatus());

        if (order.getStatus() != OrderStatusEnum.NotPay.getId()) {
            if (order.getStatus() == OrderStatusEnum.PaySuccess.getId()) {
                resultDO.setQueryConclusion(PaymentStatusQueryResultDO.QueryConclusion.SUCCESS);
            } else if (order.getStatus() == OrderStatusEnum.Closed.getId()) {
                resultDO.setQueryConclusion(PaymentStatusQueryResultDO.QueryConclusion.CLOSED);
            } else {
                resultDO.setQueryConclusion(PaymentStatusQueryResultDO.QueryConclusion.UNKNOWN);
            }
            resultDO.setMessage("order already terminal or paid, skip query");
            return resultDO;
        }

        PayChannelAudit outAudit = payChannelService.loadLatestOutByOrderId(orderId);
        if (outAudit == null) {
            resultDO.setQueryConclusion(PaymentStatusQueryResultDO.QueryConclusion.UNKNOWN);
            resultDO.setMessage("no channel out audit for current order");
            return resultDO;
        }

        ChannelTradeQueryResultDO channelResult = channelTradeQueryService.queryByOutAudit(outAudit);
        resultDO.setChannelResult(channelResult);
        if (channelResult == null || !channelResult.isQuerySuccess()) {
            resultDO.setQueryConclusion(PaymentStatusQueryResultDO.QueryConclusion.ERROR);
            resultDO.setMessage(channelResult == null ? "channel query result is null" : channelResult.getMessage());
            return resultDO;
        }

        if (channelResult.getTradeStatus() == ChannelTradeQueryResultDO.ChannelTradeStatus.SUCCESS) {
            ensureAsyncAudit(outAudit, channelResult, operator);
            triggerEngineCallback(outAudit);
            PayOrder latest = payOrderMapper.loadById(orderId);
            fillLocalStatus(resultDO, latest == null ? order.getStatus() : latest.getStatus());
            resultDO.setReconciled(true);
            resultDO.setQueryConclusion(PaymentStatusQueryResultDO.QueryConclusion.SUCCESS);
            resultDO.setMessage("channel says paid, callback triggered");
            return resultDO;
        }

        if (channelResult.getTradeStatus() == ChannelTradeQueryResultDO.ChannelTradeStatus.CLOSED) {
            resultDO.setQueryConclusion(PaymentStatusQueryResultDO.QueryConclusion.CLOSED);
        } else if (channelResult.getTradeStatus() == ChannelTradeQueryResultDO.ChannelTradeStatus.WAITING) {
            resultDO.setQueryConclusion(PaymentStatusQueryResultDO.QueryConclusion.NOT_PAID);
        } else {
            resultDO.setQueryConclusion(PaymentStatusQueryResultDO.QueryConclusion.UNKNOWN);
        }
        resultDO.setMessage("channel status=" + channelResult.getTradeStatus());
        return resultDO;
    }

    private void triggerEngineCallback(PayChannelAudit outAudit) {
        if (outAudit.getEngineId() <= 0) {
            log.warn("skip engine callback due to invalid engineId, tradeNo={}, orderId={}",
                    outAudit.getTradeNo(), outAudit.getOrderId());
            return;
        }
        PayCallbackDO callbackDO = new PayCallbackDO();
        callbackDO.setOrderId(outAudit.getOrderId());
        callbackDO.setKeyId(outAudit.getEngineId());
        callbackDO.setPayed(true);
        boolean ok = payEngineService.orderCallback(callbackDO);
        log.info("query reconcile trigger callback, tradeNo={}, orderId={}, engineId={}, ok={}",
                outAudit.getTradeNo(), outAudit.getOrderId(), outAudit.getEngineId(), ok);
    }

    private void ensureAsyncAudit(PayChannelAudit outAudit,
                                  ChannelTradeQueryResultDO channelResult,
                                  String operator) {
        PayChannelAudit existed = payChannelService.loadByTradeNoAndSource(outAudit.getTradeNo(), PaySourceEnum.AsynIn);
        if (existed != null) {
            return;
        }

        PayChannelAudit inAudit = new PayChannelAudit();
        inAudit.setUserId(outAudit.getUserId());
        inAudit.setOrderId(outAudit.getOrderId());
        inAudit.setEngineId(outAudit.getEngineId());
        inAudit.setPayChannel(outAudit.getPayChannel());
        inAudit.setPayMethod(outAudit.getPayMethod());
        inAudit.setPayAmount(outAudit.getPayAmount());
        inAudit.setStatus(outAudit.getStatus());
        inAudit.setTradeNo(outAudit.getTradeNo());
        inAudit.setOutTradeNo(channelResult.getChannelTradeNo());
        inAudit.setSource(PaySourceEnum.AsynIn.getId());
        inAudit.setMsg("reconcile:" + operator);
        inAudit.setUserIp("system");
        inAudit.setPartnerId(outAudit.getPartnerId());
        payChannelService.insert(inAudit);
    }

    private void fillLocalStatus(PaymentStatusQueryResultDO resultDO, int localStatus) {
        resultDO.setLocalStatus(localStatus);
        OrderStatusEnum statusEnum = OrderStatusEnum.getById(localStatus);
        resultDO.setLocalStatusName(statusEnum == null ? "UNKNOWN" : statusEnum.getName());
    }
}
