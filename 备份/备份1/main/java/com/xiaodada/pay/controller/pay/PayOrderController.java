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
import com.xiaodada.pay.controller.utils.UserUtils;
import com.xiaodada.pay.intf.DO.ResponseDO;
import com.xiaodada.pay.intf.VipOrderService;
import com.xiaodada.pay.intf.entity.PayOrder;
import com.xiaodada.pay.intf.entity.VipOrder;
import com.xiaodada.pay.intf.enums.BizEnum;
import com.xiaodada.pay.intf.enums.PlatformEnum;
import com.xiaodada.pay.intf.pay.PayOrderService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;


@Controller
@RequestMapping("/pay/order")
@Slf4j
public class PayOrderController extends BaseController{

    @Resource
    private PayOrderService payOrderService;



    @RequestMapping("/create")
    @ResponseBody
    public ResponseDO toPay(PayOrder order, HttpServletRequest request) throws Exception {
        log.info("to pay order ,order = :" + order);
        //1校验参数
        String ret = verifyParams(order);
        if(!StringUtils.equals(ret, SUCCESS)){
            return ResponseDO.fail(ret);
        }

        //2 判断一下 是否存在老订单，通过bizID bizOrderId -》PayOrder
        // 3 PayOrder == null -> insert ; ！= null, 直接返回payOrderId
        PayOrder payOrder = payOrderService.getByBizIdAndBizOrderId(order.getBizId(), order.getBizOrderId());
        if (payOrder != null) {
            log.info("已有订单，直接返回 payOrderId: {}", payOrder.getBizOrderId());
            return ResponseDO.fail("订单号已存在:" + payOrder.getBizOrderId(),payOrder.getBizOrderId());
        }
        else{
            int result = payOrderService.insert(order);
            if (result > 0) {
                return ResponseDO.success(order.getBizOrderId());
            } else {
                return ResponseDO.fail("创建订单失败");
            }
        }

    }


    private String verifyParams(PayOrder order){
        if(order == null){
            log.warn("");
            return "订单异常";
        }

        if(BizEnum.getById(order.getBizId()) == null || order.getBizOrderId() <=0){
            return "订单异常";
        }

        if(PlatformEnum.getById(order.getPlatformId()) == null){
            return "访问平台不正确";
        }

        if(StringUtils.isEmpty(order.getCallbackUrl())  || StringUtils.isEmpty(order.getReturnUrl())){
            return "回调参数不能为空";
        }

        return SUCCESS;
    }

}
