package com.xiaodada.pay.service.pay;


import com.xiaodada.pay.intf.DO.PayCallbackDO;
import com.xiaodada.pay.intf.entity.PayEngine;
import com.xiaodada.pay.intf.enums.EngineStatusEnum;
import com.xiaodada.pay.intf.enums.EngineTypeEnum;
import com.xiaodada.pay.intf.enums.OrderStatusEnum;
import com.xiaodada.pay.intf.mapper.PayEngineMapper;
import com.xiaodada.pay.intf.pay.PayEngineService;
import com.xiaodada.pay.intf.pay.PayUnipayService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.List;

@Service
public class PayEngineServiceImpl implements PayEngineService {
    private static final Logger log =  LoggerFactory.getLogger(PayEngineServiceImpl.class);

    @Resource
    private PayEngineMapper payEngineMapper;

    @Resource
    private PayUnipayService payUnipayService;

    @Override
    public int insert(PayEngine payEngine) {
        return payEngineMapper.insert(payEngine);
    }

    @Override
    public PayEngine loadById(int id) {
        return payEngineMapper.loadById(id);
    }

    @Override
    public int update(PayEngine payEngine) {
        return payEngineMapper.update(payEngine);
    }

    @Override
    public int updateStatusIfNotPay(PayEngine payEngine) {
        return payEngineMapper.updateStatusIfNotPay(payEngine);
    }



    @Override
    public boolean orderCallback(PayCallbackDO callbackDO) {
        //1 判断engineId,
        PayEngine totalEngine = loadById(callbackDO.getKeyId());
        if(totalEngine == null){
            return true;
        }
        //2 更新主指令/子指令。
        // 若本层已成功，仍继续向下游补偿，避免链路在 unipay/order 处残留中间态。
        if (totalEngine.getStatus() != OrderStatusEnum.PaySuccess.getId()) {
            updateStatusByMainEngineId(callbackDO.getKeyId(), OrderStatusEnum.PaySuccess, "");
        }

        callbackDO.setKeyId(totalEngine.getUnipayId());
        return payUnipayService.orderCallback(callbackDO);
    }

    @Override
    public List<PayEngine> getSubEngineList(int mainEngineId) {
        return payEngineMapper.getSubEngineList(mainEngineId);
    }

    @Override
    public PayEngine loadLatestMainByUnipayAndTypeAndStatus(int unipayId, int engineType, int status) {
        return payEngineMapper.loadLatestMainByUnipayAndTypeAndStatus(unipayId, engineType, status);
    }

    @Override
    public PayEngine loadLatestMainByOrderUnipayTypeAndStatus(int orderId, int unipayId, int engineType, int status) {
        return payEngineMapper.loadLatestMainByOrderUnipayTypeAndStatus(orderId, unipayId, engineType, status);
    }

    @Override
    public int updateStatusByMainEngineId(int engineId, OrderStatusEnum orderStatusEnum, String userIp) {
        //1 通过主指令查子指令
        List<PayEngine> engineList = getSubEngineList(engineId);
        //2 对子指令，进行更新
        if(engineList != null){
            for(PayEngine tempEngine: engineList){
                tempEngine.setStatus(orderStatusEnum.getId());
                //desc
                tempEngine.setDesc(getDesc(tempEngine.getEngineType(), orderStatusEnum, tempEngine.getAmount()));
                // 使用券
                if(tempEngine.getEngineType() == EngineTypeEnum.CouponCommand.getId()){
                    //解冻、消耗/扣减 【事务  -》定时任务来解耦】

                }
//                if(tempEngine.getEngineType() == EngineTypeEnum.ThirdPartPayCommand.getId()){
//
//                }
                //都要更新状态
                updateStatusIfNotPay(tempEngine);
            }
        }
        //3 对主指令更新status
        //更新主引擎的状态
        PayEngine engine = new PayEngine();
        engine.setId(engineId);
        engine.setDesc(getDesc(0, orderStatusEnum,null));
        engine.setStatus(orderStatusEnum.getId());
        return updateStatusIfNotPay(engine);

    }

    @Override
    public List<PayEngine> listByTypeStatusAndUpdateTime(int engineType, int status, java.util.Date start, java.util.Date end) {
        return payEngineMapper.listByTypeStatusAndUpdateTime(engineType, status, start, end);
    }

    private String getDesc(int engineType, OrderStatusEnum orderStatusEnum, BigDecimal amount){
        String desc = orderStatusEnum.getName();
        if(orderStatusEnum == OrderStatusEnum.PaySuccess){
            switch (engineType) {
                case 0:
                    desc =  orderStatusEnum.getName();
                    break;
                case 1:
                    desc =  EngineStatusEnum.CouponUsed.getName();
                    break;
                case 2:
                    desc =  EngineStatusEnum.AmountReduce.getName();
                    break;
                case 3:
                    desc = EngineStatusEnum.ThirdPartPaySuccess.getName();
                    break;
                default:
                    desc = orderStatusEnum.getName();
                    break;
            }
        }else if(orderStatusEnum == OrderStatusEnum.PayFail){
            switch (engineType) {
                case 0:
                    desc =  orderStatusEnum.getName();
                    break;
                case 1:
                    desc = EngineStatusEnum.CouponUsed.getName();
                    break;
                case 2:
                    desc =  EngineStatusEnum.AmountResume.getName();
                    break;
                case 3:
                    desc = EngineStatusEnum.ThirdPartPayFail.getName();
                    break;
                default:
                    desc = orderStatusEnum.getName();
                    break;
            }
        }
        if(amount!=null){
            desc = desc.replace("%s", amount.toString());
        }
        return desc;
    }


}
