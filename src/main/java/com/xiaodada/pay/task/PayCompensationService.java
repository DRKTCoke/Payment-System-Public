package com.xiaodada.pay.task;

import com.xiaodada.pay.intf.DO.PayCallbackDO;
import com.xiaodada.pay.intf.entity.PayChannelAudit;
import com.xiaodada.pay.intf.entity.PayEngine;
import com.xiaodada.pay.intf.entity.PayOrder;
import com.xiaodada.pay.intf.entity.PayUnipay;
import com.xiaodada.pay.intf.enums.EngineTypeEnum;
import com.xiaodada.pay.intf.enums.OrderStatusEnum;
import com.xiaodada.pay.intf.enums.PaySourceEnum;
import com.xiaodada.pay.intf.pay.PayChannelService;
import com.xiaodada.pay.intf.pay.PayEngineService;
import com.xiaodada.pay.intf.pay.PayOrderService;
import com.xiaodada.pay.intf.pay.PayUnipayService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;

@Component
@Slf4j
public class PayCompensationService {
    private static final Duration WINDOW_START_OFFSET = Duration.ofMinutes(18).plusSeconds(30);
    private static final Duration WINDOW_END_OFFSET = Duration.ofMinutes(15).minusSeconds(15);
    private static final Duration ORDER_CLOSE_WINDOW_START_OFFSET = Duration.ofMinutes(18);
    private static final Duration ORDER_CLOSE_WINDOW_END_OFFSET = Duration.ofMinutes(15);
    private static final int ORDER_CLOSE_SCAN_LIMIT = 200;

    @Resource
    private PayChannelService payChannelService;
    @Resource
    private PayEngineService payEngineService;
    @Resource
    private PayUnipayService payUnipayService;
    @Resource
    private PayOrderService payOrderService;


    public void closeTimeoutOrdersWithReconciliation() {
        Instant now = Instant.now();
        Date start = Date.from(now.minus(ORDER_CLOSE_WINDOW_START_OFFSET));
        Date end = Date.from(now.minus(ORDER_CLOSE_WINDOW_END_OFFSET));
        List<PayOrder> candidates = payOrderService.listTimeoutNotPayOrders(start, end, ORDER_CLOSE_SCAN_LIMIT);
        log.info("close timeout order scan, start={}, end={}, candidates={}", start, end, candidates.size());
        int closed = 0;
        int skippedByEvidence = 0;
        for (PayOrder order : candidates) {
            boolean hasSuccessEvidence = payChannelService.existsAsyncSuccessEvidenceByOrderId(order.getId());
            if (hasSuccessEvidence) {
                skippedByEvidence++;
                log.info("close timeout order skipped by success evidence, orderId={}", order.getId());
                continue;
            }
            int updated = payOrderService.updateStatusIfCurrent(
                    order.getId(),
                    OrderStatusEnum.NotPay.getId(),
                    OrderStatusEnum.Closed.getId());
            if (updated > 0) {
                closed++;
                log.info("close timeout order success, orderId={}", order.getId());
            }
        }
        log.info("close timeout order done, closed={}, skippedByEvidence={}", closed, skippedByEvidence);
    }

    public void compensateChannelToEngine() {
        TimeWindow window = buildWindow();
        List<PayChannelAudit> audits = payChannelService.listBySourceAndUpdateTime(
                PaySourceEnum.AsynIn,
                window.getStart(),
                window.getEnd()
        );
        log.info("compensate channel->engine scan, start={}, end={}, candidates={}", window.getStart(), window.getEnd(), audits.size());
        int compensated = 0;
        for (PayChannelAudit audit : audits) {
            if (audit.getEngineId() <= 0) {
                continue;
            }
            PayEngine engine = payEngineService.loadById(audit.getEngineId());
            if (engine == null || engine.getStatus() != OrderStatusEnum.NotPay.getId()) {
                continue;
            }
            PayCallbackDO callbackDO = new PayCallbackDO();
            callbackDO.setOrderId(audit.getOrderId());
            callbackDO.setKeyId(engine.getId());
            callbackDO.setPayed(true);
            boolean ok = payEngineService.orderCallback(callbackDO);
            compensated++;
            log.info("compensate channel->engine, tradeNo={}, engineId={}, ok={}",
                    audit.getTradeNo(), engine.getId(), ok);
        }
        log.info("compensate channel->engine done, compensated={}", compensated);
    }

    public void compensateEngineToUnipay() {
        TimeWindow window = buildWindow();
        List<PayEngine> engines = payEngineService.listByTypeStatusAndUpdateTime(
                EngineTypeEnum.TotalCommand.getId(),
                OrderStatusEnum.PaySuccess.getId(),
                window.getStart(),
                window.getEnd()
        );
        log.info("compensate engine->unipay scan, start={}, end={}, candidates={}", window.getStart(), window.getEnd(), engines.size());
        int compensated = 0;
        for (PayEngine engine : engines) {
            if (engine.getUnipayId() <= 0) {
                continue;
            }
            PayUnipay unipay = payUnipayService.loadById(engine.getUnipayId());
            if (unipay == null || unipay.getStatus() != OrderStatusEnum.NotPay.getId()) {
                continue;
            }
            PayCallbackDO callbackDO = new PayCallbackDO();
            callbackDO.setOrderId(unipay.getOrderId());
            callbackDO.setKeyId(unipay.getId());
            callbackDO.setPayed(true);
            boolean ok = payUnipayService.orderCallback(callbackDO);
            compensated++;
            log.info("compensate engine->unipay, engineId={}, unipayId={}, ok={}",
                    engine.getId(), unipay.getId(), ok);
        }
        log.info("compensate engine->unipay done, compensated={}", compensated);
    }

    public void compensateUnipayToOrder() {
        TimeWindow window = buildWindow();
        List<PayUnipay> unipays = payUnipayService.listByStatusAndUpdateTime(
                OrderStatusEnum.PaySuccess.getId(),
                window.getStart(),
                window.getEnd()
        );
        log.info("compensate unipay->order scan, start={}, end={}, candidates={}", window.getStart(), window.getEnd(), unipays.size());
        int compensated = 0;
        for (PayUnipay unipay : unipays) {
            PayOrder order = payOrderService.loadById(unipay.getOrderId());
            if (order == null || order.getStatus() != OrderStatusEnum.NotPay.getId()) {
                continue;
            }
            PayCallbackDO callbackDO = new PayCallbackDO();
            callbackDO.setOrderId(order.getId());
            callbackDO.setKeyId(order.getId());
            callbackDO.setPayed(true);
            boolean ok = payOrderService.orderCallback(callbackDO);
            if (ok) {
                compensated++;
                log.info("compensate unipay->order success, unipayId={}, orderId={}",
                        unipay.getId(), order.getId());
            } else {
                log.error("compensate unipay->order failed, unipayId={}, orderId={}",
                        unipay.getId(), order.getId());
            }
        }
        log.info("compensate unipay->order done, compensated={}", compensated);
    }

    private TimeWindow buildWindow() {
        Instant now = Instant.now();
        Instant start = now.minus(WINDOW_START_OFFSET);
        Instant end = now.minus(WINDOW_END_OFFSET);
        return new TimeWindow(Date.from(start), Date.from(end));
    }

    private static class TimeWindow {
        private final Date start;
        private final Date end;

        private TimeWindow(Date start, Date end) {
            this.start = start;
            this.end = end;
        }

        private Date getStart() {
            return start;
        }

        private Date getEnd() {
            return end;
        }
    }
}
