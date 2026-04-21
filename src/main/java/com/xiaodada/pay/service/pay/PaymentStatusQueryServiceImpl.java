package com.xiaodada.pay.service.pay;

import com.xiaodada.pay.intf.DO.ChannelTradeQueryResultDO;
import com.xiaodada.pay.intf.DO.PayCallbackDO;
import com.xiaodada.pay.intf.DO.PaymentStatusQueryResultDO;
import com.xiaodada.pay.intf.entity.PayChannelAudit;
import com.xiaodada.pay.intf.entity.PayOrder;
import com.xiaodada.pay.intf.enums.ChannelTradeStatusEnum;
import com.xiaodada.pay.intf.enums.OrderStatusEnum;
import com.xiaodada.pay.intf.enums.PaySourceEnum;
import com.xiaodada.pay.intf.enums.QueryConclusionEnum;
import com.xiaodada.pay.intf.mapper.PayOrderMapper;
import com.xiaodada.pay.intf.pay.ChannelTradeQueryService;
import com.xiaodada.pay.intf.pay.PayChannelService;
import com.xiaodada.pay.intf.pay.PayEngineService;
import com.xiaodada.pay.intf.pay.PaymentStatusQueryService;
import com.xiaodada.pay.intf.constants.RedisConstant;
import com.xiaodada.pay.intf.utils.RedisUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

@Service
@Slf4j
public class PaymentStatusQueryServiceImpl implements PaymentStatusQueryService {
    private static final int ASYNC_AUDIT_IDEMPOTENT_LOCK_SECONDS = 10;

    @Resource
    private PayOrderMapper payOrderMapper;
    @Resource
    private PayChannelService payChannelService;
    @Resource
    private ChannelTradeQueryService channelTradeQueryService;
    @Resource
    private PayEngineService payEngineService;
    @Resource
    private RedisUtils redisUtils;
    @Resource
    private RedisConstant redisConstant;

    @Override
    public PaymentStatusQueryResultDO queryAndReconcileByOrderId(int orderId, String operator) {
        PaymentStatusQueryResultDO resultDO = new PaymentStatusQueryResultDO();
        resultDO.setOrderId(orderId);

        PayOrder order = payOrderMapper.loadById(orderId);
        if (order == null) {
            resultDO.setQueryConclusion(QueryConclusionEnum.ERROR);
            resultDO.setMessage("order not found");
            return resultDO;
        }
        fillLocalStatus(resultDO, order.getStatus());

        if (order.getStatus() != OrderStatusEnum.NotPay.getId()) {
            if (order.getStatus() == OrderStatusEnum.PaySuccess.getId()) {
                resultDO.setQueryConclusion(QueryConclusionEnum.SUCCESS);
            } else if (order.getStatus() == OrderStatusEnum.Cancelled.getId()) {
                resultDO.setQueryConclusion(QueryConclusionEnum.CLOSED);
            } else {
                resultDO.setQueryConclusion(QueryConclusionEnum.UNKNOWN);
            }
            resultDO.setMessage("order already terminal or paid, skip query");
            return resultDO;
        }

        if (payChannelService.existsAsyncSuccessEvidenceByOrderId(orderId)) {
            PayChannelAudit successOutAudit = payChannelService.loadLatestSuccessOutByOrderId(orderId);
            if (successOutAudit == null) {
                resultDO.setQueryConclusion(QueryConclusionEnum.ERROR);
                resultDO.setMessage("async success evidence found but matched out audit missing");
                return resultDO;
            }
            triggerEngineCallback(successOutAudit);
            PayOrder latest = payOrderMapper.loadById(orderId);
            fillLocalStatus(resultDO, latest == null ? order.getStatus() : latest.getStatus());
            resultDO.setReconciled(true);
            resultDO.setQueryConclusion(QueryConclusionEnum.SUCCESS);
            resultDO.setMessage("local async success evidence found, callback triggered");
            return resultDO;
        }

        java.util.List<PayChannelAudit> outAudits = payChannelService.listOutByOrderId(orderId);
        if (outAudits == null || outAudits.isEmpty()) {
            // 关单判定规则：
            // 1. 没有 Out 流水，说明订单未真正触达渠道域，可直接按未支付处理。
            // 2. 有 Out 流水时，才依赖渠道查单结果决定是否关闭。
            resultDO.setQueryConclusion(QueryConclusionEnum.NOT_PAID);
            resultDO.setMessage("no channel out audit for current order, treat as not paid");
            return resultDO;
        }

        boolean seenWaiting = false;
        boolean seenClosed = false;
        ChannelTradeQueryResultDO lastResult = null;
        for (PayChannelAudit outAudit : outAudits) {
            ChannelTradeQueryResultDO channelResult = channelTradeQueryService.queryByOutAudit(outAudit);
            lastResult = channelResult;
            if (channelResult == null || !channelResult.isQuerySuccess()) {
                if (channelResult != null && channelResult.isTimeout()) {
                    resultDO.setChannelResult(channelResult);
                    resultDO.setQueryConclusion(QueryConclusionEnum.ERROR);
                    resultDO.setMessage("支付渠道查询超时，请稍后重试");
                    return resultDO;
                }
                continue;
            }

            if (channelResult.getTradeStatus() == ChannelTradeStatusEnum.SUCCESS) {
                resultDO.setChannelResult(channelResult);
                ensureAsyncAudit(outAudit, channelResult, operator);
                triggerEngineCallback(outAudit);
                PayOrder latest = payOrderMapper.loadById(orderId);
                fillLocalStatus(resultDO, latest == null ? order.getStatus() : latest.getStatus());
                resultDO.setReconciled(true);
                resultDO.setQueryConclusion(QueryConclusionEnum.SUCCESS);
                resultDO.setMessage("channel says paid, callback triggered");
                return resultDO;
            }

            if (channelResult.getTradeStatus() == ChannelTradeStatusEnum.WAITING) {
                seenWaiting = true;
            } else if (channelResult.getTradeStatus() == ChannelTradeStatusEnum.CLOSED) {
                seenClosed = true;
            }
        }

        resultDO.setChannelResult(lastResult);
        if (seenWaiting) {
            resultDO.setQueryConclusion(QueryConclusionEnum.NOT_PAID);
            resultDO.setMessage("channel status=WAITING");
            return resultDO;
        }
        if (seenClosed && outAudits.size() > 0) {
            resultDO.setQueryConclusion(QueryConclusionEnum.CLOSED);
            resultDO.setMessage("channel status=CLOSED");
            return resultDO;
        }
        resultDO.setQueryConclusion(QueryConclusionEnum.ERROR);
        resultDO.setMessage(lastResult == null ? "channel query result is null" : lastResult.getMessage());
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
        String lockKey = String.format("pay:reconcile:asynin:%s:%s", redisConstant.getEnvName(), outAudit.getTradeNo());
        boolean lockOk = true;
        try {
            lockOk = redisUtils.setNxEx(lockKey, "1", ASYNC_AUDIT_IDEMPOTENT_LOCK_SECONDS);
        } catch (Exception e) {
            // Redis 异常时不阻断主流程：继续尝试写库，由数据库唯一约束做最终兜底
            log.error("reconcile async-audit lock exception, tradeNo={}, lockKey={}",
                    outAudit.getTradeNo(), lockKey, e);
        }

        if (!lockOk) {
            PayChannelAudit again = payChannelService.loadByTradeNoAndSource(outAudit.getTradeNo(), PaySourceEnum.AsynIn);
            if (again != null) {
                return;
            }
            log.warn("reconcile async-audit lock hit but record not found yet, skip this round, tradeNo={}, lockKey={}",
                    outAudit.getTradeNo(), lockKey);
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
        //暂不设置明确Msg
        //inAudit.setMsg("reconcile:" + operator);
        inAudit.setMsg("success");
        inAudit.setUserIp("system");
        inAudit.setPartnerId(outAudit.getPartnerId());
        try {
            payChannelService.insert(inAudit);
        } catch (Exception e) {
            PayChannelAudit duplicate = payChannelService.loadByTradeNoAndSource(outAudit.getTradeNo(), PaySourceEnum.AsynIn);
            if (duplicate != null) {
                log.info("reconcile async-audit duplicate insert ignored, tradeNo={}", outAudit.getTradeNo());
                return;
            }
            throw e;
        }
    }

    private void fillLocalStatus(PaymentStatusQueryResultDO resultDO, int localStatus) {
        resultDO.setLocalStatus(localStatus);
        OrderStatusEnum statusEnum = OrderStatusEnum.getById(localStatus);
        resultDO.setLocalStatusName(statusEnum == null ? "UNKNOWN" : statusEnum.getName());
    }
}
