package com.xiaodada.pay.service.pay;


import com.xiaodada.pay.intf.DO.PayCallbackDO;
import com.xiaodada.pay.intf.entity.PayUnipay;
import com.xiaodada.pay.intf.enums.OrderStatusEnum;
import com.xiaodada.pay.intf.mapper.PayOrderMapper;
import com.xiaodada.pay.intf.mapper.PayUnipayMapper;
import com.xiaodada.pay.intf.pay.PayOrderService;
import com.xiaodada.pay.intf.pay.PayUnipayService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;

@Service
@Slf4j
public class PayUnipayServiceImpl implements PayUnipayService {


    @Resource
    private PayUnipayMapper payUnipayMapper;
    @Resource
    private PayOrderService payOrderService;

    @Resource
    private PayOrderMapper payOrderMapper;

    @Override
    public PayUnipay loadById(int id) {
        return payUnipayMapper.loadById(id);
    }

    @Override
    public int insert(PayUnipay payUnipay) {
        return payUnipayMapper.insert(payUnipay);
    }

    @Override
    public int update(PayUnipay payUnipay) {
        return payUnipayMapper.update(payUnipay);
    }

    @Override
    public int updateStatusIfNotPay(PayUnipay payUnipay) {
        return payUnipayMapper.updateStatusIfNotPay(payUnipay);
    }

    @Override
    public boolean orderCallback(PayCallbackDO callbackDO) {
        //1 keyid, unipay
        PayUnipay unipay = loadById(callbackDO.getKeyId());

        //2 不存在则返回；若本层已成功，仍继续向订单域补偿，避免 order 卡在未支付。
        if(unipay == null){
            log.info("pay unipay is wrong");
            return true;
        }

        //3 更新 0-》1。若已是成功态，则跳过本层更新但继续推进下游。
        if (unipay.getStatus() != OrderStatusEnum.PaySuccess.getId()) {
            unipay.setStatus(OrderStatusEnum.PaySuccess.getId());
            updateStatusIfNotPay(unipay);
        }

        //4 回调 payOrder
        callbackDO.setNotifyChannel(unipay.getPayChannel());
        callbackDO.setNotifyMethod(unipay.getPayMethod());
        callbackDO.setKeyId(unipay.getOrderId());
        return payOrderService.orderCallback(callbackDO);
    }

    @Override
    public java.util.List<PayUnipay> listByStatusAndUpdateTime(int status, java.util.Date start, java.util.Date end) {
        return payUnipayMapper.listByStatusAndUpdateTime(status, start, end);
    }
    @Override
    @Transactional(rollbackFor = Exception.class)
    public PayUnipay createOrReuseWithOrderLock(PayUnipay payUnipay, long reuseWindowMillis) {
        payOrderMapper.lockIdForUpdate(payUnipay.getOrderId());

        PayUnipay latestNotPay = payUnipayMapper.loadLatestNotPay(payUnipay.getUserId(),
                payUnipay.getOrderId(), payUnipay.getPayChannel(), payUnipay.getPayMethod());
        if (latestNotPay != null && latestNotPay.getAddTime() != null) {
            long diff = System.currentTimeMillis() - latestNotPay.getAddTime().getTime();
            if (diff >= 0 && diff <= reuseWindowMillis) {
                return latestNotPay;
            }
        }

        payUnipayMapper.insert(payUnipay);
        return payUnipay;
    }

    @Override
    public PayUnipay loadLatestNotPay(int userId, int orderId, int payChannel, int payMethod) {
        return payUnipayMapper.loadLatestNotPay(userId, orderId, payChannel, payMethod);
    }

    @Override
    public PayUnipay loadLatestByStatus(int userId, int orderId, int payChannel, int payMethod, int status) {
        return payUnipayMapper.loadLatestByStatus(userId, orderId, payChannel, payMethod, status);
    }

}
