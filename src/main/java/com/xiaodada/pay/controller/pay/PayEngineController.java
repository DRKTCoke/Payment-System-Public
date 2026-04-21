/*
 * Copyright 2013-2018 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.xiaodada.pay.controller.pay;

import com.xiaodada.pay.controller.BaseController;
import com.xiaodada.pay.controller.utils.IPUtil;
import com.xiaodada.pay.intf.DO.PayChannelDO;
import com.xiaodada.pay.intf.DO.PayUnipayDO;
import com.xiaodada.pay.intf.DO.ResponseDO;
import com.xiaodada.pay.intf.entity.Coupon;
import com.xiaodada.pay.intf.entity.PayEngine;
import com.xiaodada.pay.intf.enums.*;
import com.xiaodada.pay.intf.pay.PayEngineService;
import com.xiaodada.pay.intf.pay.PayOrderService;
import com.xiaodada.pay.intf.pay.PayUnipayService;
import com.xiaodada.pay.intf.utils.HttpClientUtils;
import com.xiaodada.pay.intf.utils.JsonUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;


@Controller
@RequestMapping("/pay/engine")
@Slf4j
public class PayEngineController extends BaseController{

    private static final long ENGINE_REUSE_WINDOW_MILLIS = Duration.ofMinutes(15).toMillis();

    @Resource
    private PayOrderService payOrderService;

    @Resource
    private PayUnipayService payUnipayService;
    @Resource
    private PayEngineService payEngineService;


    @RequestMapping("/ajax/toPay")
    @ResponseBody
    public ResponseDO toPay(PayUnipayDO unipayDO, HttpServletRequest request)  {
        log.info("to pay unipay  , unipay = :" + unipayDO);

        String userIP = IPUtil.getRequestIP(request);

        PayEngine latestPaidEngine = payEngineService.loadLatestMainByOrderUnipayTypeAndStatus(
                unipayDO.getOrderId(), unipayDO.getUnipayId(), EngineTypeEnum.TotalCommand.getId(),
                OrderStatusEnum.PaySuccess.getId());
        if (latestPaidEngine != null) {
            log.warn("paid engine idempotent hit, orderId={}, unipayId={}, engineId={}",
                    unipayDO.getOrderId(), unipayDO.getUnipayId(), latestPaidEngine.getId());
            return ResponseDO.fail("订单已支付，请勿重复发起支付");
        }

        PayEngine totalPayEngine = payEngineService.loadLatestMainByUnipayAndTypeAndStatus(
                unipayDO.getUnipayId(), EngineTypeEnum.TotalCommand.getId(), OrderStatusEnum.NotPay.getId());
        if (totalPayEngine != null && totalPayEngine.getAddTime() != null) {
            long diff = System.currentTimeMillis() - totalPayEngine.getAddTime().getTime();
            if (diff >= 0 && diff <= ENGINE_REUSE_WINDOW_MILLIS) {
                log.info("reuse latest payEngine, orderId={}, unipayId={}, engineId={}, diffMs={}",
                        unipayDO.getOrderId(), unipayDO.getUnipayId(), totalPayEngine.getId(), diff);
                return callChannel(unipayDO, totalPayEngine.getId());
            }
        }

        // 1 先插主指令
        totalPayEngine = generatePayEngine(unipayDO ,userIP, unipayDO.getAmount(), EngineTypeEnum.TotalCommand, null,  OrderStatusEnum.NotPay, 0);
        payEngineService.insert(totalPayEngine);

        //2 循环子指令 ，判断支付是否完成
        Coupon couponDO = new Coupon();
        couponDO.setAmount(new BigDecimal(50));
        unipayDO.setCouponNum("");
        return parse(unipayDO, userIP, couponDO, totalPayEngine);


    }


    //处理生成所有 子指令
    private ResponseDO parse(PayUnipayDO unipayDO, String userIp,
                             Coupon couponDO, PayEngine totalPayEngine){
        //券：
        ResponseDO responseDO = parseCouponPay(unipayDO, userIp, couponDO, totalPayEngine);
        if(responseDO.isSuccess()){
            return responseDO;
        }


        //余额：


        //如果支付没有完成，需要跳转第三方支付
        PayEngine thirdPayEngine = generatePayEngine(unipayDO, userIp,unipayDO.getAmount(), EngineTypeEnum.ThirdPartPayCommand,
                EngineStatusEnum.ThirdPartPayStart, OrderStatusEnum.NotPay, totalPayEngine.getId());
        payEngineService.insert(thirdPayEngine);
        return callChannel(unipayDO, totalPayEngine.getId());
    }

    private ResponseDO parseCouponPay(PayUnipayDO unipayDO, String userIp,
                                      Coupon couponDO, PayEngine totalPayEngine) {
        if(StringUtils.isEmpty(unipayDO.getCouponNum()) || couponDO == null){
            return new ResponseDO(false, "不使用券支付", null);
        }
        couponDO.setStatus(1);
        // couponService.update(couponDO);

        PayEngine couponPayEngine = generatePayEngine(unipayDO, userIp, couponDO.getAmount(),EngineTypeEnum.CouponCommand,
                EngineStatusEnum.CouponUsed,OrderStatusEnum.NotPay,totalPayEngine.getId());
        payEngineService.insert(couponPayEngine);
        //判断券支付金额是否满足
        if(unipayDO.getAmount().compareTo(couponDO.getAmount())<=0){
            unipayDO.setAmount(BigDecimal.ZERO);
            return new ResponseDO(true,SUCCESS, totalPayEngine);
        }else{
            unipayDO.setAmount(unipayDO.getAmount().subtract(couponDO.getAmount()));
        }
        return new ResponseDO(false, "成功使用券支付", null);
    }


    private ResponseDO callChannel(PayUnipayDO unipayDO, int engineId) {
        //调用 payChannel  进行跳转
        PayChannelDO channelDO = new PayChannelDO();
        channelDO.setAmount(unipayDO.getAmount());
        channelDO.setOrderId(unipayDO.getOrderId());
        channelDO.setPayChannel(unipayDO.getPayChannel());
        channelDO.setPayMethod(unipayDO.getPayMethod());
        channelDO.setUserId(unipayDO.getUserId());
        channelDO.setUnipayId(engineId);
        channelDO.setUserIp(unipayDO.getUserIp());
        channelDO.setExpireAt(unipayDO.getExpireAt());

        String json = JsonUtils.toStr(channelDO);
        Map<String, String> map = JsonUtils.convert2Map(json);

        String ret = HttpClientUtils.executePostHttpClientUTF("http://127.0.0.1:8080/pay/channel/ajax/toPay", map);
        log.info("to pay order, engineId={}, ret={}", engineId, ret);

        return (ResponseDO) JsonUtils.convert(ret, ResponseDO.class);
    }


    private PayEngine generatePayEngine(PayUnipayDO unipayDO, String userIp,
                                        BigDecimal amount, EngineTypeEnum engineTypeEnum, EngineStatusEnum engineStatusEnum,
                                        OrderStatusEnum orderStatusEnum, int mainEngineId) {
        String desc = orderStatusEnum.getName();
        if(engineStatusEnum!=null){
            desc = String.format(engineStatusEnum.getName(),amount);
        }
        PayEngine payEngine = new PayEngine();
        payEngine.setAmount(amount);
        payEngine.setDesc(desc);
        payEngine.setEngineType(engineTypeEnum.getId());
        payEngine.setMainEngineId(mainEngineId);
        payEngine.setOrderId(unipayDO.getOrderId());
        payEngine.setUnipayId(unipayDO.getUnipayId());
        payEngine.setStatus(engineTypeEnum == EngineTypeEnum.CouponCommand? 1:orderStatusEnum.getId());//若使用券，则把券的状态设为已用
        payEngine.setUserId(unipayDO.getUserId());
        payEngine.setUserIp(userIp);
        return payEngine;
    }



}
