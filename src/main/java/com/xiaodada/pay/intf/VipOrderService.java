package com.xiaodada.pay.intf;


import com.xiaodada.pay.intf.entity.VipOrder;

public interface VipOrderService {

    VipOrder loadById(int id);

    int insert(VipOrder vipOrder);

    int update(VipOrder vipOrder);

    java.util.List<VipOrder> listByUserId(int userId);

}
