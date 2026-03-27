package com.xiaodada.pay.intf.pay;

import com.xiaodada.pay.intf.DO.PaymentStatusQueryResultDO;

public interface PaymentStatusQueryService {

    PaymentStatusQueryResultDO queryAndReconcileByOrderId(int orderId, String operator);
}
