package com.xiaodada.pay.service.pay;


import com.xiaodada.pay.intf.DO.PayCallbackDO;
import com.xiaodada.pay.intf.DO.PaymentStatusQueryResultDO;
import com.xiaodada.pay.intf.entity.PayOrder;
import com.xiaodada.pay.intf.enums.BizEnum;
import com.xiaodada.pay.intf.enums.OrderStatusEnum;
import com.xiaodada.pay.intf.enums.QueryConclusionEnum;
import com.xiaodada.pay.intf.mapper.PayOrderMapper;
import com.xiaodada.pay.intf.pay.PayOrderService;
import com.xiaodada.pay.intf.pay.PayChannelService;
import com.xiaodada.pay.intf.utils.HttpClientUtils;
import com.xiaodada.pay.intf.pay.PaymentStatusQueryService;
import com.xiaodada.pay.task.BizCallbackAckHelper;
import com.xiaodada.pay.task.PayBizCallbackRetryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

@Service
@Slf4j
public class PayOrderServiceImpl implements PayOrderService {

    private static final Duration ORDER_CLOSE_WINDOW_START_OFFSET = Duration.ofMinutes(18);
    private static final Duration ORDER_CLOSE_WINDOW_END_OFFSET = Duration.ofMinutes(15);
    private static final int ORDER_CLOSE_SCAN_LIMIT = 200;

    @Resource
    private PayOrderMapper payOrderMapper;

    @Resource
    private PayBizCallbackRetryService payBizCallbackRetryService;

    @Resource
    private PayChannelService payChannelService;
    @Resource
    private PaymentStatusQueryService paymentStatusQueryService;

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
        //2 是不是重复支付
        if( order.getStatus() == OrderStatusEnum.PaySuccess.getId()){
            //是重复支付 -》退款 最新的这一笔退款
        }
        //3 更新状态
        order.setStatus(OrderStatusEnum.PaySuccess.getId());
        int updated = updateStatusIfNotPay(order);
        if (updated == 0) {
            return true;
        }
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
                order.getCallbackUrl(),
                ret,
                syncSuccess
        );
        return true;
    }

    @Override
    public void closeTimeoutOrdersWithReconciliation() {
        Instant now = Instant.now();
        Date start = Date.from(now.minus(ORDER_CLOSE_WINDOW_START_OFFSET));
        Date end = Date.from(now.minus(ORDER_CLOSE_WINDOW_END_OFFSET));
        List<PayOrder> candidates = listTimeoutNotPayOrders(start, end, ORDER_CLOSE_SCAN_LIMIT);
        log.info("close timeout order scan, start={}, end={}, candidates={}", start, end, candidates.size());
        int closed = 0;
        int skippedByEvidence = 0;
        int skippedByUncertain = 0;
        for (PayOrder order : candidates) {
            PaymentStatusQueryResultDO queryResult = paymentStatusQueryService
                    .queryAndReconcileByOrderId(order.getId(), "close-timeout-job");
            if (queryResult != null && queryResult.getLocalStatus() == OrderStatusEnum.PaySuccess.getId()) {
                log.info("close timeout order skipped by channel query paid, orderId={}", order.getId());
                continue;
            }
            if (queryResult == null
                    || (queryResult.getQueryConclusion() != QueryConclusionEnum.NOT_PAID
                    && queryResult.getQueryConclusion() != QueryConclusionEnum.CLOSED)) {
                skippedByUncertain++;
                log.warn("close timeout order skipped by uncertain query conclusion, orderId={}, conclusion={}, message={}",
                        order.getId(),
                        queryResult == null ? null : queryResult.getQueryConclusion(),
                        queryResult == null ? "query result is null" : queryResult.getMessage());
                continue;
            }
            boolean hasSuccessEvidence = payChannelService.existsAsyncSuccessEvidenceByOrderId(order.getId());
            if (hasSuccessEvidence) {
                skippedByEvidence++;
                log.info("close timeout order skipped by success evidence, orderId={}", order.getId());
                continue;
            }
            int updated = updateStatusIfCurrent(order.getId(), OrderStatusEnum.NotPay.getId(), OrderStatusEnum.Closed.getId());
            if (updated > 0) {
                closed++;
                notifyBizOrderStatus(order, OrderStatusEnum.Closed.getId());
                log.info("close timeout order success, orderId={}", order.getId());
            }
        }
        log.info("close timeout order done, closed={}, skippedByEvidence={}, skippedByUncertain={}",
                closed, skippedByEvidence, skippedByUncertain);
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
