package com.xiaodada.pay.intf.pay;


import com.xiaodada.pay.intf.entity.PayChannelAudit;

public interface PayChannelService {

    PayChannelAudit loadById(int id);

    int insert(PayChannelAudit payChannel);

}
