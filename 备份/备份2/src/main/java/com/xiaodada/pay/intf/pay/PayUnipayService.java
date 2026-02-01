package com.xiaodada.pay.intf.pay;


import com.xiaodada.pay.intf.entity.PayUnipay;

public interface PayUnipayService {

     PayUnipay loadById(int id);

     int insert(PayUnipay payUnipay);

     int update(PayUnipay payUnipay);

}
