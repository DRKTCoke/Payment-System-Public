package com.xiaodada.pay.task;

import com.xiaodada.pay.intf.entity.PayBizNotify;
import com.xiaodada.pay.intf.mapper.PayBizNotifyMapper;
import com.xiaodada.pay.intf.utils.HttpClientUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class PayBizCallbackRetryService {

    private static final int[] RETRY_MINUTES = new int[]{1, 3, 5};

    @Resource
    private PayBizNotifyMapper payBizNotifyMapper;

    public void recordSyncCallbackResultIfAbsent(int payOrderId,
                                                 int bizId,
                                                 int bizOrderId,
                                                 int userId,
                                                 String amount,
                                                 int status,
                                                 String callbackUrl,
                                                 String lastResponse,
                                                 boolean syncSuccess) {
        PayBizNotify existing = payBizNotifyMapper.loadByPayOrderId(payOrderId);
        if (existing != null) {
            return;
        }
        PayBizNotify notify = new PayBizNotify();
        notify.setPayOrderId(payOrderId);
        notify.setBizId(bizId);
        notify.setBizOrderId(bizOrderId);
        notify.setUserId(userId);
        notify.setAmount(amount);
        notify.setStatus(status);
        notify.setCallbackUrl(callbackUrl);
        notify.setLastResponse(lastResponse);
        if (syncSuccess) {
            notify.setNotifyStatus(1);
            notify.setNotifyCount(1);
            notify.setNextNotifyTime(null);
        } else {
            notify.setNotifyStatus(0);
            notify.setNotifyCount(0);
            notify.setNextNotifyTime(new Date(System.currentTimeMillis() + RETRY_MINUTES[0] * 60L * 1000L));
        }
        payBizNotifyMapper.insert(notify);
    }

    public void retryDueCallbacks() {
        List<PayBizNotify> dueList = payBizNotifyMapper.listDue(200);
        log.info("biz callback retry scan, size={}", dueList.size());
        for (PayBizNotify notify : dueList) {
            tryNotify(notify);
        }
    }

    private void tryNotify(PayBizNotify notify) {
        int currentCount = notify.getNotifyCount();
        if (currentCount >= RETRY_MINUTES.length) {
            payBizNotifyMapper.updateNotify(notify.getId(), 3, currentCount, null, "MAX_RETRY_REACHED");
            return;
        }

        Map<String, String> map = new HashMap<String, String>();
        map.put("bizOrderId", String.valueOf(notify.getBizOrderId()));
        map.put("amount", notify.getAmount());
        map.put("userId", String.valueOf(notify.getUserId()));
        map.put("status", String.valueOf(notify.getStatus()));
        String ret;
        try {
            ret = HttpClientUtils.executePostHttpClientUTF("http://127.0.0.1:8080" + notify.getCallbackUrl(), map);
        } catch (Exception e) {
            ret = "EXCEPTION:" + e.getMessage();
        }

        int nextCount = currentCount + 1;
        if (BizCallbackAckHelper.isSuccessAck(ret)) {
            payBizNotifyMapper.updateNotify(notify.getId(), 1, nextCount, null, ret);
            log.info("biz callback notify success, payOrderId={}, retryCount={}", notify.getPayOrderId(), nextCount);
            return;
        }

        if (nextCount >= RETRY_MINUTES.length) {
            payBizNotifyMapper.updateNotify(notify.getId(), 3, nextCount, null, ret);
            log.warn("biz callback notify failed, payOrderId={}, retryCount={}, final=true, ret={}",
                    notify.getPayOrderId(), nextCount, ret);
            return;
        }

        Date nextNotifyTime = new Date(System.currentTimeMillis() + RETRY_MINUTES[nextCount] * 60L * 1000L);
        payBizNotifyMapper.updateNotify(notify.getId(), 2, nextCount, nextNotifyTime, ret);
        log.warn("biz callback notify failed, payOrderId={}, retryCount={}, nextNotifyTime={}, ret={}",
                notify.getPayOrderId(), nextCount, nextNotifyTime, ret);
    }
}
