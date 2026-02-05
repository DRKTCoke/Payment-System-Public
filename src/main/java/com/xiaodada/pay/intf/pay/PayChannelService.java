package com.xiaodada.pay.intf.pay;


import com.xiaodada.pay.intf.entity.PayChannelAudit;
import com.xiaodada.pay.intf.enums.PaySourceEnum;

public interface PayChannelService {

    PayChannelAudit loadById(int id);

    int insert(PayChannelAudit payChannel);

    PayChannelAudit loadByTradeNoAndSource(String tradeNo, PaySourceEnum paySourceEnum);

    java.util.List<PayChannelAudit> listBySourceAndUpdateTime(PaySourceEnum paySourceEnum,
                                                              java.util.Date start,
                                                              java.util.Date end);

}
