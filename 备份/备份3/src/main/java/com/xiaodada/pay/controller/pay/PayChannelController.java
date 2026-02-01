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
import com.xiaodada.pay.intf.DO.PayChannelDO;
import com.xiaodada.pay.intf.DO.PayUnipayDO;
import com.xiaodada.pay.intf.DO.ResponseDO;
import com.xiaodada.pay.intf.entity.PayOrder;
import com.xiaodada.pay.intf.entity.PayUnipay;
import com.xiaodada.pay.intf.enums.OrderStatusEnum;
import com.xiaodada.pay.intf.enums.PayChannelEnum;
import com.xiaodada.pay.intf.enums.PayMethodEnum;
import com.xiaodada.pay.intf.pay.PayOrderService;
import com.xiaodada.pay.intf.pay.PayStrategy;
import com.xiaodada.pay.intf.pay.PayUnipayService;
import com.xiaodada.pay.service.pay.PayStrategyFactory;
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


@Controller
@RequestMapping("/pay/channel")
@Slf4j
public class PayChannelController extends BaseController{

    @Resource
    private PayOrderService payOrderService;

    @Resource
    private PayStrategyFactory payStrategyFactory;



    @RequestMapping("/ajax/toPay")
    @ResponseBody
    public ResponseDO toPay(PayChannelDO channelDO, HttpServletRequest request)  {
        log.info("to pay channel  , channelDO = :" + channelDO);
        //1 参数检验

        //1 找到对应的支付渠道和方式 对应的返回url

        PayChannelEnum channelEnum = PayChannelEnum.getById(channelDO.getPayChannel());
        PayMethodEnum methodEnum = PayMethodEnum.getById(channelDO.getPayMethod());

        PayStrategy strategy = payStrategyFactory.getStrategy(channelEnum, methodEnum);

        String url = strategy.pay(channelDO);

        return ResponseDO.success(url);
    }



}
