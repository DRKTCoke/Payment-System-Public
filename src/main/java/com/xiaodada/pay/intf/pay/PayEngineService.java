package com.xiaodada.pay.intf.pay;


import com.xiaodada.pay.intf.DO.PayCallbackDO;
import com.xiaodada.pay.intf.entity.PayEngine;
import com.xiaodada.pay.intf.enums.OrderStatusEnum;

import java.util.List;

public interface PayEngineService {

    public int insert(PayEngine payEngine);

    public PayEngine loadById(int id);

    public int update(PayEngine payEngine);

    boolean orderCallback(PayCallbackDO callbackDO);

    public List<PayEngine> getSubEngineList(int mainEngineId);

    PayEngine loadLatestMainByUnipayAndTypeAndStatus(int unipayId, int engineType, int status);

    PayEngine loadLatestMainByOrderUnipayTypeAndStatus(int orderId, int unipayId, int engineType, int status);

    /*****
     *  通过主engindId，更新所有的子指令和主指令
     * @param engineId
     * @param orderStatusEnum
     * @param userIp
     * @return
     */
    public int updateStatusByMainEngineId(int engineId, OrderStatusEnum orderStatusEnum, String userIp);

    int updateStatusIfNotPay(PayEngine payEngine);

    java.util.List<PayEngine> listByTypeStatusAndUpdateTime(int engineType,
                                                            int status,
                                                            java.util.Date start,
                                                            java.util.Date end);



}
