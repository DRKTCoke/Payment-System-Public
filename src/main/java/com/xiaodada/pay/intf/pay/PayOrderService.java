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

    java.util.List<PayOrder> listTimeoutNotPayOrders(java.util.Date start, java.util.Date end, int limit);

    int updateStatusIfCurrent(int id, int expectedStatus, int targetStatus);

    void closeTimeoutOrdersWithReconciliation();

}
