package com.xiaodada.pay.service.pay;


import com.xiaodada.pay.intf.DO.PayCallbackDO;
import com.xiaodada.pay.intf.entity.PayUnipay;
import com.xiaodada.pay.intf.enums.OrderStatusEnum;
import com.xiaodada.pay.intf.mapper.PayUnipayMapper;
import com.xiaodada.pay.intf.pay.PayOrderService;
import com.xiaodada.pay.intf.pay.PayUnipayService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

@Service
@Slf4j
public class PayUnipayServiceImpl implements PayUnipayService {


    @Resource
    private PayUnipayMapper payUnipayMapper;
    @Resource
    private PayOrderService payOrderService;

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

        //2 如果有成功的，那是
        if(unipay == null || unipay.getStatus() == OrderStatusEnum.PaySuccess.getId()){
            log.info("pay unipay is wrong");
            return true;
        }

        //3 更新 0-》1
        unipay.setStatus(OrderStatusEnum.PaySuccess.getId());
        int updated = updateStatusIfNotPay(unipay);
        if (updated == 0) {
            return true;
        }

        //4 回调 payOrder
        callbackDO.setKeyId(unipay.getOrderId());
        return payOrderService.orderCallback(callbackDO);
    }

    @Override
    public java.util.List<PayUnipay> listByStatusAndUpdateTime(int status, java.util.Date start, java.util.Date end) {
        return payUnipayMapper.listByStatusAndUpdateTime(status, start, end);
    }
    @Override
    public PayUnipay loadLatestNotPay(int userId, int orderId, int payChannel, int payMethod) {
        return payUnipayMapper.loadLatestNotPay(userId, orderId, payChannel, payMethod);
    }

}
