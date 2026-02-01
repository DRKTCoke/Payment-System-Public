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
import com.xiaodada.pay.controller.utils.UserUtils;
import com.xiaodada.pay.intf.DO.PayChannelDO;
import com.xiaodada.pay.intf.DO.PayUnipayDO;
import com.xiaodada.pay.intf.DO.ResponseDO;
import com.xiaodada.pay.intf.entity.PayOrder;
import com.xiaodada.pay.intf.entity.PayUnipay;
import com.xiaodada.pay.intf.entity.VipOrder;
import com.xiaodada.pay.intf.enums.*;
import com.xiaodada.pay.intf.pay.PayOrderService;
import com.xiaodada.pay.intf.pay.PayUnipayService;
import com.xiaodada.pay.intf.utils.HttpClientUtils;
import com.xiaodada.pay.intf.utils.JsonUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.util.Map;


@Controller
@RequestMapping("/pay/unipay")
@Slf4j
public class PayUnipayController extends BaseController{

    @Resource
    private PayOrderService payOrderService;

    @Resource
    private PayUnipayService payUnipayService;

    @GetMapping("/{orderId}")
    public String toPay(@PathVariable int orderId, Model model,  HttpServletRequest request) throws Exception {
        log.info("to pay unipay ,orderId =" + orderId);


        int userId = UserUtils.dealuser(DOMAIN, request);
        if(userId == 0){
            return "redirect:" + "/u/login?callback=/pay/unipay/" + orderId;
        }

        PayOrder payOrder = payOrderService.loadById(orderId);
        //如果是null，或者是订单状态不是未支付
        if (payOrder == null || payOrder.getUserId() != userId || payOrder.getStatus() != OrderStatusEnum.NotPay.getId()) {
            log.warn("fail to validateOrder");
            return "redirect:/";
        }

        model.addAttribute("order", payOrder);
        return "cashier";
    }

    /****
     * 加幂等
     * @param unipayDO
     * @param request
     * @return
     */
    @RequestMapping("/ajax/toPay")
    @ResponseBody
    public ResponseDO toPay(PayUnipayDO unipayDO, HttpServletRequest request)  {
        log.info("to pay unipay  , unipay = :" + unipayDO);

        //1 参数检验
        String ret = validate(unipayDO);
        if(!StringUtils.equals(ret, SUCCESS)){
            log.info("123" + ret);
            return ResponseDO.fail(ret);
        }
       //2 入库
        PayUnipay unipay = new PayUnipay();
        unipay.setAmount(unipayDO.getAmount());
        unipay.setCouponId(0);
        unipay.setOrderId(unipayDO.getOrderId());
        unipay.setPayChannel(unipayDO.getPayChannel());
        unipay.setPayMethod(unipayDO.getPayMethod());
        unipay.setUserId(unipayDO.getUserId());

        payUnipayService.insert(unipay);

        // 3 调用渠道域，返回url给前端页面跳转
        PayChannelDO channelDO = new PayChannelDO();
        channelDO.setAmount(unipayDO.getAmount());
        channelDO.setOrderId(unipayDO.getOrderId());
        channelDO.setPayChannel(unipayDO.getPayChannel());
        channelDO.setPayMethod(unipayDO.getPayMethod());
        channelDO.setPayPlatform(PlatformEnum.PC.getId());
        channelDO.setUnipayId(unipay.getId());
        channelDO.setUserId(unipayDO.getUserId());

        String json = JsonUtils.toStr(channelDO);
        Map<String ,String > map = JsonUtils.convert2Map(json);

        String ret1 = HttpClientUtils.executePostHttpClientUTF("http://127.0.0.1:8080/pay/channel/ajax/toPay", map);
        log.info("to pay order , ret =:" + ret1);


        return (ResponseDO) JsonUtils.convert(ret1, ResponseDO.class);
    }

    private String validate(PayUnipayDO unipayDO) {
        log.info("开始校验渠道支付参数");
        if (unipayDO == null) {
            return "参数不存在";
        }
        if (unipayDO.getOrderId() <= 0
                || unipayDO.getAmount().compareTo(BigDecimal.ZERO) == -1) {
            return "参数不正确";
        }
        // 支付渠道和支付方式是否存在
        PayChannelEnum payChannel = PayChannelEnum.getById(unipayDO.getPayChannel());
        PayMethodEnum payMethod = PayMethodEnum.getById(unipayDO.getPayMethod());
        if (payChannel == null || payMethod == null) {
            return "支付渠道或者支付方式不存在";
        }
        //增加BeanUtils.

        PayOrder payOrder = payOrderService.loadById(unipayDO.getOrderId());
        //到这一步早在业务层就已经调用PayOrder的createOrder将其状态修改为NotPay了，这里如果不是NotPay,都是错误的
        //还有这里注意对payOrder的归属的校验
        if (payOrder == null || payOrder.getUserId()!=unipayDO.getUserId()||
                payOrder.getStatus() != OrderStatusEnum.NotPay.getId()) {
            return "参数不正确";
        }
        return SUCCESS;

    }

}
