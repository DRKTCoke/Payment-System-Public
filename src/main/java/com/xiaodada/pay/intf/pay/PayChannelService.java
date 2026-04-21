package com.xiaodada.pay.intf.pay;


import com.xiaodada.pay.intf.entity.PayChannelAudit;
import com.xiaodada.pay.intf.enums.PaySourceEnum;

public interface PayChannelService {

    PayChannelAudit loadById(int id);

    int insert(PayChannelAudit payChannel);

    PayChannelAudit loadByTradeNoAndSource(String tradeNo, PaySourceEnum paySourceEnum);

    PayChannelAudit loadLatestOutByOrderChannelMethod(int userId, int orderId, int payChannel, int payMethod);

    PayChannelAudit loadLatestOutByOrderId(int orderId);

    java.util.List<PayChannelAudit> listOutByOrderId(int orderId);

    PayChannelAudit loadLatestSuccessOutByOrderId(int orderId);

    PayChannelAudit loadAsyncInByEngineOrderChannelMethod(int engineId, int orderId, int payChannel, int payMethod);

    java.util.List<PayChannelAudit> listBySourceAndUpdateTime(PaySourceEnum paySourceEnum,
                                                              java.util.Date start,
                                                              java.util.Date end);

    boolean existsAsyncSuccessEvidenceByOrderId(int orderId);

}
