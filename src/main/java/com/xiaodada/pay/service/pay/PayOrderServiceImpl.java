package com.xiaodada.pay.service.pay;


import com.xiaodada.pay.intf.DO.PayCallbackDO;
import com.xiaodada.pay.intf.entity.PayOrder;
import com.xiaodada.pay.intf.entity.PayRefund;
import com.xiaodada.pay.intf.enums.BizEnum;
import com.xiaodada.pay.intf.enums.OrderStatusEnum;
import com.xiaodada.pay.intf.enums.RefundStatusEnum;
import com.xiaodada.pay.intf.enums.RefundTypeEnum;
import com.xiaodada.pay.intf.mapper.PayRefundMapper;
import com.xiaodada.pay.intf.mapper.PayOrderMapper;
import com.xiaodada.pay.intf.utils.HttpClientUtils;
import com.xiaodada.pay.intf.pay.PayOrderService;
import com.xiaodada.pay.task.BizCallbackAckHelper;
import com.xiaodada.pay.task.PayBizCallbackRetryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.Map;

@Service
@Slf4j
public class PayOrderServiceImpl implements PayOrderService {
    @Resource
    private PayOrderMapper payOrderMapper;

    @Resource
    private PayBizCallbackRetryService payBizCallbackRetryService;

    @Resource
    private PayRefundMapper payRefundMapper;

    @Override
    public PayOrder loadById(int id) {
        return payOrderMapper.loadById(id);
    }

    @Override
    public int insert(PayOrder order) {
        return payOrderMapper.insert(order);
    }

    @Override
    public int update(PayOrder order) {
        return payOrderMapper.update(order);
    }

    @Override
    public int updateStatusIfNotPay(PayOrder order) {
        return payOrderMapper.updateStatusIfNotPay(order);
    }

    @Override
    public java.util.List<PayOrder> listTimeoutNotPayOrders(java.util.Date start, java.util.Date end, int limit) {
        return payOrderMapper.listTimeoutNotPayOrders(start, end, limit);
    }

    @Override
    public int updateStatusIfCurrent(int id, int expectedStatus, int targetStatus) {
        return payOrderMapper.updateStatusIfCurrent(id, expectedStatus, targetStatus);
    }

    @Override
    public PayOrder loadByBizIdAndBizOrderId(BizEnum bizEnum, int bizOrderId) {
        return payOrderMapper.loadByBizIdAndBizOrderId(bizEnum.getId(), bizOrderId);
    }


    @Override
    public boolean orderCallback(PayCallbackDO callbackDO) {
        //1 pay order存不存在
        PayOrder order = loadById(callbackDO.getKeyId());
        if(order == null){
            return false;
        }
        //3 更新状态
        order.setStatus(OrderStatusEnum.PaySuccess.getId());
        int updated = updateStatusIfNotPay(order);
        if (updated == 0) {
            handleCasFailedOrderCallback(order, callbackDO);
            return true;
        }
        payOrderMapper.updateSuccessMeta(order.getId(), null, callbackDO.getNotifyChannel());
        //4 先同步回调业务端，失败后再进入增量保底通知（1m/3m/5m）
        Map<String, String> map = new HashMap<String, String>();
        map.put("bizOrderId", order.getBizOrderId() + "");
        map.put("amount", order.getAmount().toString());
        map.put("userId", order.getUserId() + "");
        map.put("status", OrderStatusEnum.PaySuccess.getId() + "");

        String ret;
        try {
            ret = HttpClientUtils.executePostHttpClientUTF("http://127.0.0.1:8080" + order.getCallbackUrl(), map);
        } catch (Exception e) {
            ret = "EXCEPTION:" + e.getMessage();
        }
        log.info("biz callback sync ret={}, payOrderId={}", ret, order.getId());

        boolean syncSuccess = BizCallbackAckHelper.isSuccessAck(ret);
        payBizCallbackRetryService.recordSyncCallbackResultIfAbsent(
                order.getId(),
                order.getBizId(),
                order.getBizOrderId(),
                order.getUserId(),
                order.getAmount().toString(),
                OrderStatusEnum.PaySuccess.getId(),
                order.getCallbackUrl(),
                ret,
                syncSuccess
        );
        return true;
    }

    private void handleCasFailedOrderCallback(PayOrder order, PayCallbackDO callbackDO) {
        PayOrder latestOrder = loadById(order.getId());
        if (latestOrder != null) {
            order = latestOrder;
        }
        Integer currentNotifyChannel = callbackDO.getNotifyChannel();
        Integer successNotifyChannel = order.getSuccessNotifyChannel();
        if (currentNotifyChannel <= 0) {
            log.warn("order callback CAS failed but notifyChannel missing, payOrderId={}", order.getId());
            return;
        }
        if (successNotifyChannel != null && successNotifyChannel.equals(currentNotifyChannel)) {
            log.info("order callback duplicate hit, payOrderId={}, notifyChannel={}",
                    order.getId(), currentNotifyChannel);
            return;
        }
        String tradeNo = buildDuplicateTradeNo(order.getId(), currentNotifyChannel);
        PayRefund existing = payRefundMapper.loadByTradeNoAndRefundType(
                tradeNo,
                RefundTypeEnum.DuplicatePaymentRefund.getId());
        if (existing != null) {
            log.info("duplicate payment candidate already recorded, payOrderId={}, notifyChannel={}, refundId={}",
                    order.getId(), currentNotifyChannel, existing.getId());
            return;
        }

        PayRefund refund = new PayRefund();
        refund.setPayOrderId(order.getId());
        refund.setTradeNo(tradeNo);
        refund.setOutTradeNo(null);
        refund.setEngineId(null);
        refund.setUnipayId(null);
        refund.setPayChannel(currentNotifyChannel);
        refund.setPayMethod(callbackDO.getNotifyMethod());
        refund.setPayAmount(order.getAmount());
        refund.setRefundType(RefundTypeEnum.DuplicatePaymentRefund.getId());
        refund.setStatus(RefundStatusEnum.WaitRefund.getId());
        refund.setReason("duplicate payment candidate by notifyChannel");
        refund.setRetryCount(0);
        refund.setLastResponse(null);
        refund.setOperator("system");
        payRefundMapper.insert(refund);
        log.warn("duplicate payment candidate recorded, payOrderId={}, notifyChannel={}, refundId={}",
                order.getId(), currentNotifyChannel, refund.getId());
    }

    private String buildDuplicateTradeNo(int payOrderId, int notifyChannel) {
        return "DUP-" + payOrderId + "-" + notifyChannel;
    }

    private void notifyBizOrderStatus(PayOrder order, int status) {
        Map<String, String> map = new HashMap<String, String>();
        map.put("bizOrderId", order.getBizOrderId() + "");
        map.put("amount", order.getAmount().toString());
        map.put("userId", order.getUserId() + "");
        map.put("status", status + "");

        String ret;
        try {
            ret = HttpClientUtils.executePostHttpClientUTF("http://127.0.0.1:8080" + order.getCallbackUrl(), map);
        } catch (Exception e) {
            ret = "EXCEPTION:" + e.getMessage();
        }
        log.info("biz status callback ret={}, payOrderId={}, status={}", ret, order.getId(), status);
    }

}
