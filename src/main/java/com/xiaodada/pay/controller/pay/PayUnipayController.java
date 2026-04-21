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
import com.xiaodada.pay.intf.constants.RedisConstant;
import com.xiaodada.pay.intf.entity.PayOrder;
import com.xiaodada.pay.intf.entity.PayUnipay;
import com.xiaodada.pay.intf.entity.VipOrder;
import com.xiaodada.pay.intf.enums.*;
import com.xiaodada.pay.intf.pay.PayOrderService;
import com.xiaodada.pay.intf.pay.PayUnipayService;
import com.xiaodada.pay.intf.utils.HttpClientUtils;
import com.xiaodada.pay.intf.utils.JsonUtils;
import com.xiaodada.pay.intf.utils.RedisUtils;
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
import java.util.Date;
import java.util.Map;


@Controller
@RequestMapping("/pay/unipay")
@Slf4j
public class PayUnipayController extends BaseController{

    private static final int INIT_PAY_IDEMPOTENT_LOCK_SECONDS = 5;
    /**
     * 与业务订单 15 分钟有效期保持一致：同一订单在有效期内重复点击同一渠道，复用同一条 unipay 记录。
     */
    private static final long UNIPAY_REUSE_WINDOW_MILLIS = 15 * 60_000L;

    @Resource
    private PayOrderService payOrderService;

    @Resource
    private PayUnipayService payUnipayService;

    @Resource
    private RedisUtils redisUtils;

    @Resource
    private RedisConstant redisConstant;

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
    public ResponseDO toPay(PayUnipayDO unipayDO, HttpServletRequest request) throws Exception {
        log.info("to pay unipay  , unipay = :" + unipayDO);

        int loginUserId = UserUtils.dealuser(DOMAIN, request);
        if (loginUserId == 0) {
            return ResponseDO.fail("请先登录");
        }
        if (unipayDO != null) {
            // userId 只能以会话用户为准，避免请求参数伪造
            unipayDO.setUserId(loginUserId);
            unipayDO.setUserIp(IPUtil.getRequestIP(request));
        }

        //1 参数检验
        String ret = validate(unipayDO);
        if(!StringUtils.equals(ret, SUCCESS)){
            log.info("123" + ret);
            return ResponseDO.fail(ret);
        }
        unipayDO.setExpireAt(calculateExpireAt(unipayDO.getOrderId()));

        //2 Redis 幂等：5 秒内同用户+同订单+同渠道+同方式只允许一个请求进入
        String lockKey = String.format("pay:init:unipay:%s:%d:%d:%d:%d",
                redisConstant.getEnvName(),
                unipayDO.getUserId(),
                unipayDO.getOrderId(),
                unipayDO.getPayChannel(),
                unipayDO.getPayMethod());
        boolean degradeToDbLockPath = false;
        try {
            boolean lockOk = redisUtils.setNxEx(lockKey, "1", INIT_PAY_IDEMPOTENT_LOCK_SECONDS);
            if(lockOk){
            log.info("init pay idempotent trylock, orderId={}, userId={}, lockKey={}",
                    unipayDO.getOrderId(), unipayDO.getUserId(), lockKey);
            }
            if (!lockOk) {
                log.warn("init pay idempotent lock hit, orderId={}, userId={}, lockKey={}",
                        unipayDO.getOrderId(), unipayDO.getUserId(), lockKey);
                return ResponseDO.fail("请求处理中，请勿重复提交");
            }
        } catch (Exception e) {
            // Redis 异常时降级：使用 DB 行锁兜底，避免并发插入重复 unipay
            degradeToDbLockPath = true;
            log.error("init pay idempotent lock unavailable, degrade to db lock path, orderId={}, userId={}, lockKey={}",
                    unipayDO.getOrderId(), unipayDO.getUserId(), lockKey, e);
        }

        PayUnipay unipay = new PayUnipay();
        unipay.setAmount(unipayDO.getAmount());
        unipay.setCouponId(0);
        unipay.setOrderId(unipayDO.getOrderId());
        unipay.setPayChannel(unipayDO.getPayChannel());
        unipay.setPayMethod(unipayDO.getPayMethod());
        unipay.setUserId(unipayDO.getUserId());

        //3 幂等：同一订单+同渠道+同方式，若历史上已支付成功，直接拒绝再次发起，避免重复支付。
        PayUnipay latestPaid = payUnipayService.loadLatestByStatus(unipayDO.getUserId(),
                unipayDO.getOrderId(), unipayDO.getPayChannel(), unipayDO.getPayMethod(),
                OrderStatusEnum.PaySuccess.getId());
        if (latestPaid != null) {
            log.warn("paid unipay idempotent hit, orderId={}, userId={}, paidUnipayId={}",
                    unipayDO.getOrderId(), unipayDO.getUserId(), latestPaid.getId());
            return ResponseDO.fail("订单已支付，请勿重复发起支付");
        }

        //4 复用：同一订单+同渠道+同方式，优先复用已有未支付 unipay，避免重复插入
        PayUnipay latestNotPay;
        if (degradeToDbLockPath) {
            PayUnipay lockedResult = payUnipayService.createOrReuseWithOrderLock(unipay, UNIPAY_REUSE_WINDOW_MILLIS);
            unipayDO.setUnipayId(lockedResult.getId());
            return callEngine(unipayDO);
        } else {
            latestNotPay = payUnipayService.loadLatestNotPay(unipayDO.getUserId(),
                    unipayDO.getOrderId(), unipayDO.getPayChannel(), unipayDO.getPayMethod());
        }

        if (latestNotPay != null && latestNotPay.getAddTime() != null) {
            long diff = System.currentTimeMillis() - latestNotPay.getAddTime().getTime();
            if (diff >= 0 && diff <= UNIPAY_REUSE_WINDOW_MILLIS) {
                log.info("reuse latest unipay, orderId={}, userId={}, unipayId={}, diffMs={}",
                        unipayDO.getOrderId(), unipayDO.getUserId(), latestNotPay.getId(), diff);
                unipayDO.setUnipayId(latestNotPay.getId());
                return callEngine(unipayDO);
            }
        }

        //5 入库
        payUnipayService.insert(unipay);

        unipayDO.setUnipayId(unipay.getId());

        // 6 调用指令域，返回url给前端页面跳转
        return callEngine(unipayDO);

    }


    private ResponseDO callEngine(PayUnipayDO unipayDO) {
        String json = JsonUtils.toStr(unipayDO);

        Map<String, String> map = JsonUtils.convert2Map(json);

        String url = HttpClientUtils.executePostHttpClientUTF( "http://127.0.0.1:8080/pay/engine/ajax/toPay", map );

        log.info("ret1 = :" + url);

        return (ResponseDO) JsonUtils.convert(url, ResponseDO.class);
    }

    private String validate(PayUnipayDO unipayDO) {
        log.info("开始校验渠道支付参数");
        if (unipayDO == null) {
            return "参数不存在";
        }
        if (unipayDO.getOrderId() <= 0 || unipayDO.getAmount() == null
                || unipayDO.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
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

        // 金额必须与订单金额一致，防止前端参数篡改
        if (payOrder.getAmount() == null || payOrder.getAmount().compareTo(unipayDO.getAmount()) != 0) {
            return "参数不正确";
        }
        return SUCCESS;

    }

    private long calculateExpireAt(int orderId) {
        PayOrder payOrder = payOrderService.loadById(orderId);
        Date baseTime = payOrder != null ? payOrder.getAddTime() : null;
        long baseMillis = baseTime != null ? baseTime.getTime() : System.currentTimeMillis();
        return baseMillis + UNIPAY_REUSE_WINDOW_MILLIS;
    }

}
