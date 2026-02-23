package com.xiaodada.pay.intf.pay;


import com.xiaodada.pay.intf.DO.PayCallbackDO;
import com.xiaodada.pay.intf.entity.PayOrder;
import com.xiaodada.pay.intf.enums.BizEnum;

public interface PayOrderService {

    PayOrder loadById(int id);

    int insert(PayOrder order);

    int update(PayOrder order);

    PayOrder loadByBizIdAndBizOrderId(BizEnum bizEnum, int bizOrderId);


    boolean orderCallback(PayCallbackDO callbackDO);

    int updateStatusIfNotPay(PayOrder order);




}
