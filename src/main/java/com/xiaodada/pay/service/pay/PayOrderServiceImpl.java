package com.xiaodada.pay.service.pay;


import com.xiaodada.pay.intf.DO.PayCallbackDO;
import com.xiaodada.pay.intf.DO.PaymentStatusQueryResultDO;
import com.xiaodada.pay.intf.entity.PayOrder;
import com.xiaodada.pay.intf.enums.BizEnum;
import com.xiaodada.pay.intf.enums.OrderStatusEnum;
import com.xiaodada.pay.intf.enums.QueryConclusionEnum;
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
        log.warn("closeTimeoutOrdersWithReconciliation in PayOrderServiceImpl is deprecated, " +
                "please use PayOrderCloseReconcileService from scheduler flow");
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
