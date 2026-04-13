package com.xiaodada.pay.task;

import com.xiaodada.pay.intf.DO.PaymentStatusQueryResultDO;
import com.xiaodada.pay.intf.entity.PayOrder;
import com.xiaodada.pay.intf.enums.OrderStatusEnum;
import com.xiaodada.pay.intf.enums.QueryConclusionEnum;
import com.xiaodada.pay.intf.mapper.PayOrderMapper;
import com.xiaodada.pay.intf.pay.PayChannelService;
import com.xiaodada.pay.intf.pay.PaymentStatusQueryService;
import com.xiaodada.pay.intf.utils.HttpClientUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class PayOrderCloseReconcileService {

    private static final Duration ORDER_CLOSE_WINDOW_START_OFFSET = Duration.ofMinutes(18);
    private static final Duration ORDER_CLOSE_WINDOW_END_OFFSET = Duration.ofMinutes(15);
    private static final int ORDER_CLOSE_SCAN_LIMIT = 200;

    @Resource
    private PaymentStatusQueryService paymentStatusQueryService;
    @Resource
    private PayChannelService payChannelService;
    @Resource
    private PayOrderMapper payOrderMapper;
    @Resource
    private PayBizCallbackRetryService payBizCallbackRetryService;

    public void closeTimeoutOrdersWithReconciliation() {
        Instant now = Instant.now();
        Date start = Date.from(now.minus(ORDER_CLOSE_WINDOW_START_OFFSET));
        Date end = Date.from(now.minus(ORDER_CLOSE_WINDOW_END_OFFSET));
        List<PayOrder> candidates = payOrderMapper.listTimeoutNotPayOrders(start, end, ORDER_CLOSE_SCAN_LIMIT);
        log.info("close timeout order scan, start={}, end={}, candidates={}", start, end, candidates.size());
        int closed = 0;
        int skippedByEvidence = 0;
        int skippedByUncertain = 0;
        for (PayOrder order : candidates) {
            PaymentStatusQueryResultDO queryResult = paymentStatusQueryService
                    .queryAndReconcileByOrderId(order.getId(), "close-timeout-job");
            if (queryResult != null && queryResult.getLocalStatus() == OrderStatusEnum.PaySuccess.getId()) {
                log.info("close timeout order skipped, local status already paid after reconciliation, orderId={}", order.getId());
                continue;
            }
            if (queryResult == null
                    || (queryResult.getQueryConclusion() != QueryConclusionEnum.NOT_PAID
                    && queryResult.getQueryConclusion() != QueryConclusionEnum.CLOSED)) {
                skippedByUncertain++;
                log.warn("close timeout order skipped, query result still uncertain, orderId={}, conclusion={}, message={}",
                        order.getId(),
                        queryResult == null ? null : queryResult.getQueryConclusion(),
                        queryResult == null ? "query result is null" : queryResult.getMessage());
                continue;
            }
            boolean hasSuccessEvidence = payChannelService.existsAsyncSuccessEvidenceByOrderId(order.getId());
            if (hasSuccessEvidence) {
                skippedByEvidence++;
                log.info("close timeout order skipped, async success evidence exists, orderId={}", order.getId());
                continue;
            }
            int updated = payOrderMapper.updateStatusIfCurrent(order.getId(), OrderStatusEnum.NotPay.getId(), OrderStatusEnum.Cancelled.getId());
            if (updated > 0) {
                closed++;
                notifyBizOrderStatus(order, OrderStatusEnum.Cancelled.getId());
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

        boolean syncSuccess = BizCallbackAckHelper.isSuccessAck(ret);
        payBizCallbackRetryService.recordSyncCallbackResultIfAbsent(
                order.getId(),
                order.getBizId(),
                order.getBizOrderId(),
                order.getUserId(),
                order.getAmount().toString(),
                status,
                order.getCallbackUrl(),
                ret,
                syncSuccess
        );
    }
}
