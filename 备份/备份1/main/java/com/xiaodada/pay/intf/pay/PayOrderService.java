package com.xiaodada.pay.intf.pay;


import com.xiaodada.pay.intf.entity.PayOrder;

public interface PayOrderService {

    PayOrder loadById(int id);

    int insert(PayOrder order);

    int update(PayOrder order);

    PayOrder getByBizIdAndBizOrderId(int bizId, int bizOrderId);


}
