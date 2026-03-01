package com.xiaodada.pay.intf.pay;


import com.xiaodada.pay.intf.DO.PayCallbackDO;
import com.xiaodada.pay.intf.entity.PayUnipay;

public interface PayUnipayService {

     PayUnipay loadById(int id);

     int insert(PayUnipay payUnipay);

    int update(PayUnipay payUnipay);

    boolean orderCallback(PayCallbackDO callbackDO);

    int updateStatusIfNotPay(PayUnipay payUnipay);

    java.util.List<PayUnipay> listByStatusAndUpdateTime(int status, java.util.Date start, java.util.Date end);

    PayUnipay loadLatestNotPay(int userId, int orderId, int payChannel, int payMethod);

    PayUnipay loadLatestByStatus(int userId, int orderId, int payChannel, int payMethod, int status);

    PayUnipay createOrReuseWithOrderLock(PayUnipay payUnipay, long reuseWindowMillis);

}
