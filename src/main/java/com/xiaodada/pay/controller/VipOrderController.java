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

package com.xiaodada.pay.controller;

import com.xiaodada.pay.controller.utils.CookieUtil;
import com.xiaodada.pay.controller.utils.IPUtil;
import com.xiaodada.pay.controller.utils.UserUtils;
import com.xiaodada.pay.intf.DO.PayBizInfoDO;
import com.xiaodada.pay.intf.DO.PaymentStatusQueryResultDO;
import com.xiaodada.pay.intf.DO.ResponseDO;
import com.xiaodada.pay.intf.UserService;
import com.xiaodada.pay.intf.VipOrderService;
import com.xiaodada.pay.intf.constants.CookieConstant;
import com.xiaodada.pay.intf.constants.KeyConstant;
import com.xiaodada.pay.intf.entity.PayOrder;
import com.xiaodada.pay.intf.entity.User;
import com.xiaodada.pay.intf.entity.VipOrder;
import com.xiaodada.pay.intf.enums.BizEnum;
import com.xiaodada.pay.intf.enums.OrderStatusEnum;
import com.xiaodada.pay.intf.enums.PlatformEnum;
import com.xiaodada.pay.intf.pay.PayOrderService;
import com.xiaodada.pay.intf.pay.PaymentStatusQueryService;
import com.xiaodada.pay.intf.utils.HttpClientUtils;
import com.xiaodada.pay.intf.utils.JsonUtils;
import com.xiaodada.pay.intf.utils.security.MD5Signature;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


@Controller
@RequestMapping("/vip/order")
@Slf4j
public class VipOrderController extends BaseController{

    private static final long PAY_CONTINUE_WINDOW_MILLIS = Duration.ofMinutes(15).toMillis();

    @Resource
    private VipOrderService vipOrderService;

    @Resource
    private PayOrderService payOrderService;

    @Resource
    private PaymentStatusQueryService paymentStatusQueryService;

    @GetMapping("/toPay")
    public String toPay( Model model, HttpServletRequest request) throws Exception {
        log.info("to pay vip order");

        int userId = UserUtils.dealuser(DOMAIN, request);
        if(userId == 0){
            return "redirect:" + "/u/login?callback=/vip/order/toPay";
        }
        model.addAttribute("goods", "618超值会员卡");
        model.addAttribute("amount", "298");
        model.addAttribute("isLogin", true);
        return "vipOrder";
    }

    @GetMapping("/list")
    public String list(Model model, HttpServletRequest request) throws Exception {
        int userId = UserUtils.dealuser(DOMAIN, request);
        if (userId == 0) {
            return "redirect:" + "/u/login?callback=/vip/order/list";
        }

        List<VipOrder> vipOrders = vipOrderService.listByUserId(userId);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (VipOrder vipOrder : vipOrders) {
            Map<String, Object> row = new HashMap<>();
            row.put("vipOrder", vipOrder);
            OrderStatusEnum bizStatus = OrderStatusEnum.getById(vipOrder.getStatus());
            row.put("bizStatus", bizStatus == null ? "未知" : bizStatus.getName());

            boolean canContinuePay = bizStatus == OrderStatusEnum.NotPay;
            boolean canRefund = bizStatus == OrderStatusEnum.PaySuccess;
            row.put("canContinuePay", canContinuePay);
            row.put("canRefund", canRefund);

            PayOrder payOrder = payOrderService.loadByBizIdAndBizOrderId(BizEnum.VIP, vipOrder.getId());
            row.put("paymentHint", buildPaymentHint(bizStatus, payOrder));
            rows.add(row);
        }

        model.addAttribute("rows", rows);
        model.addAttribute("isLogin", true);
        return "vipOrderList";
    }

    @GetMapping("/detail/{bizOrderId}")
    public String detail(@org.springframework.web.bind.annotation.PathVariable int bizOrderId,
                         Model model,
                         HttpServletRequest request) throws Exception {
        int userId = UserUtils.dealuser(DOMAIN, request);
        if (userId == 0) {
            return "redirect:" + "/u/login?callback=/vip/order/detail/" + bizOrderId;
        }

        VipOrder vipOrder = vipOrderService.loadById(bizOrderId);
        if (vipOrder == null || vipOrder.getUserId() != userId) {
            return "redirect:/vip/order/list";
        }

        OrderStatusEnum bizStatus = OrderStatusEnum.getById(vipOrder.getStatus());
        PayOrder payOrder = payOrderService.loadByBizIdAndBizOrderId(BizEnum.VIP, bizOrderId);
        model.addAttribute("vipOrder", vipOrder);
        model.addAttribute("bizStatus", bizStatus == null ? "未知" : bizStatus.getName());
        model.addAttribute("canContinuePay", bizStatus == OrderStatusEnum.NotPay);
        model.addAttribute("payOrderId", payOrder == null ? 0 : payOrder.getId());
        model.addAttribute("payOrderStatusId", payOrder == null ? -1 : payOrder.getStatus());
        model.addAttribute("isLogin", true);
        return "vipOrderDetail";
    }


    @RequestMapping("/ajax/toPay")
    @ResponseBody
    public ResponseDO toPay(BigDecimal amount, HttpServletRequest request) throws Exception {
        log.info("amount = :" + amount);
        //校验参数
        if(amount == null || amount.compareTo(BigDecimal.ZERO) <= 0){
            return ResponseDO.fail("金额为空");
        }
        // 1 登录
        int userId = UserUtils.dealuser(DOMAIN, request);
        if(userId == 0){
            return ResponseDO.fail(NOT_LOGIN);
        }
        //2 落地
        VipOrder vipOrder = new VipOrder();
        vipOrder.setUserId(userId);
        vipOrder.setAmount(amount);
        vipOrderService.insert(vipOrder);
        //3 调用 pay order -> payOrderid


        PayOrder order = new PayOrder();
        order.setUserId(userId);
        order.setAmount(vipOrder.getAmount());
        order.setBizId(BizEnum.VIP.getId());
        order.setBizOrderId(vipOrder.getId());
        order.setStatus(OrderStatusEnum.NotPay.getId());
        order.setCallbackUrl("/vip/order/orderCallback");
        order.setReturnUrl("/vip/order/toPay");
        order.setPlatformId(PlatformEnum.PC.getId());
        order.setTitle("VIP订单" + vipOrder.getId());
        order.setMsg("发起支付");
        order.setUserIp(IPUtil.getRequestIP(request));


        String json = JsonUtils.toStr(order);
        Map<String ,String > map = JsonUtils.convert2Map(json);

        String ret = HttpClientUtils.executePostHttpClientUTF("http://127.0.0.1:8080/pay/order/create", map);
        log.info("to pay order , ret =:" + ret);

        return (ResponseDO) JsonUtils.convert(ret, ResponseDO.class);

    }


    @PostMapping("/ajax/retryPay")
    @ResponseBody
    public ResponseDO retryPay(int bizOrderId, HttpServletRequest request) throws Exception {
        int userId = UserUtils.dealuser(DOMAIN, request);
        if (userId == 0) {
            return ResponseDO.fail(NOT_LOGIN);
        }

        VipOrder vipOrder = vipOrderService.loadById(bizOrderId);
        if (vipOrder == null || vipOrder.getUserId() != userId) {
            return ResponseDO.fail("业务订单不存在");
        }
        if (vipOrder.getStatus() == OrderStatusEnum.PaySuccess.getId()) {
            return ResponseDO.fail("业务订单已支付");
        }

        PayOrder payOrder = payOrderService.loadByBizIdAndBizOrderId(BizEnum.VIP, bizOrderId);
        // UserId也许不用校验
        if (payOrder == null || payOrder.getUserId() != userId) {
            return ResponseDO.fail("订单不存在");
        }
        if (payOrder.getStatus() != OrderStatusEnum.NotPay.getId()) {
            return ResponseDO.fail("订单状态不支持继续支付");
        }
        if (isExpired(payOrder.getAddTime(), PAY_CONTINUE_WINDOW_MILLIS)) {
            return ResponseDO.fail("订单超过15分钟未支付，请重新下单");
        }

        return ResponseDO.success("/pay/order/" + payOrder.getId());
    }

    @PostMapping("/ajax/refund")
    @ResponseBody
    public ResponseDO refundPlaceholder(int bizOrderId, HttpServletRequest request) throws Exception {
        int userId = UserUtils.dealuser(DOMAIN, request);
        if (userId == 0) {
            return ResponseDO.fail(NOT_LOGIN);
        }

        VipOrder vipOrder = vipOrderService.loadById(bizOrderId);
        if (vipOrder == null || vipOrder.getUserId() != userId) {
            return ResponseDO.fail("业务订单不存在");
        }

        PayOrder payOrder = payOrderService.loadByBizIdAndBizOrderId(BizEnum.VIP, bizOrderId);
        // UserId也许不用校验
        if (payOrder == null || payOrder.getUserId() != userId) {
            return ResponseDO.fail("订单不存在");
        }
        if (payOrder.getStatus() != OrderStatusEnum.PaySuccess.getId()) {
            return ResponseDO.fail("仅已支付订单可申请退款");
        }

        return ResponseDO.fail("退款功能建设中，后续补充真实退款逻辑", bizOrderId);
    }

    @PostMapping("/ajax/queryPayStatus")
    @ResponseBody
    public ResponseDO queryPayStatus(int bizOrderId, HttpServletRequest request) throws Exception {
        int userId = UserUtils.dealuser(DOMAIN, request);
        if (userId == 0) {
            return ResponseDO.fail(NOT_LOGIN);
        }

        VipOrder vipOrder = vipOrderService.loadById(bizOrderId);
        if (vipOrder == null || vipOrder.getUserId() != userId) {
            return ResponseDO.fail("业务订单不存在");
        }

        PayOrder payOrder = payOrderService.loadByBizIdAndBizOrderId(BizEnum.VIP, bizOrderId);
        if (payOrder == null || payOrder.getUserId() != userId) {
            return ResponseDO.fail("支付单不存在");
        }

        PaymentStatusQueryResultDO resultDO = null;
        if (payOrder.getStatus() == OrderStatusEnum.NotPay.getId()) {
            resultDO = paymentStatusQueryService.queryAndReconcileByOrderId(payOrder.getId(), "biz-detail-manual");
            payOrder = payOrderService.loadById(payOrder.getId());
        }

        boolean bizUpdated = syncBizOrderStatusFromPayOrder(vipOrder, payOrder);

        Map<String, Object> data = new HashMap<String, Object>();
        data.put("bizOrderId", vipOrder.getId());
        data.put("bizStatus", vipOrder.getStatus());
        data.put("payOrderId", payOrder.getId());
        data.put("payOrderStatus", payOrder.getStatus());
        data.put("bizUpdated", bizUpdated);
        if (resultDO != null) {
            data.put("queryConclusion", resultDO.getQueryConclusion());
            data.put("message", resultDO.getMessage());
        } else {
            data.put("message", "支付单已是终态，已按业务域视角同步结果");
        }
        return ResponseDO.success(data);
    }

    private boolean isExpired(java.util.Date addTime, long windowMillis) {
        if (addTime == null) {
            return true;
        }
        long diff = System.currentTimeMillis() - addTime.getTime();
        return diff > windowMillis;
    }

    private String buildPaymentHint(OrderStatusEnum bizStatus, PayOrder payOrder) {
        if (bizStatus == null || payOrder == null) {
            return "";
        }

        if (bizStatus == OrderStatusEnum.NotPay) {
            if (payOrder.getStatus() != OrderStatusEnum.NotPay.getId()) {
                return "支付状态同步中，请稍后刷新";
            }
            if (isExpired(payOrder.getAddTime(), PAY_CONTINUE_WINDOW_MILLIS)) {
                return "支付单超过15分钟未支付，继续支付可能失败";
            }
            return "";
        }

        if (bizStatus == OrderStatusEnum.PaySuccess
                && payOrder.getStatus() != OrderStatusEnum.PaySuccess.getId()) {
            return "支付结果回写中，请稍后刷新";
        }

        return "";
    }

    private boolean syncBizOrderStatusFromPayOrder(VipOrder vipOrder, PayOrder payOrder) {
        if (vipOrder == null || payOrder == null) {
            return false;
        }
        if (payOrder.getStatus() == OrderStatusEnum.PaySuccess.getId()
                && vipOrder.getStatus() != OrderStatusEnum.PaySuccess.getId()) {
            vipOrder.setStatus(OrderStatusEnum.PaySuccess.getId());
            vipOrderService.update(vipOrder);
            return true;
        }
        if (payOrder.getStatus() == OrderStatusEnum.Closed.getId()
                && vipOrder.getStatus() == OrderStatusEnum.NotPay.getId()) {
            vipOrder.setStatus(OrderStatusEnum.Closed.getId());
            vipOrderService.update(vipOrder);
            return true;
        }
        return false;
    }

    @PostMapping("/orderCallback")
    @ResponseBody
    public ResponseDO callback(PayBizInfoDO infoDO, HttpServletRequest request){
        VipOrder order = vipOrderService.loadById(infoDO.getBizOrderId());
        if(order == null){
            return ResponseDO.fail("biz order not found");
        }

        int callbackStatus = infoDO.getStatus() == null ? OrderStatusEnum.PaySuccess.getId() : infoDO.getStatus();
        if (callbackStatus == OrderStatusEnum.Closed.getId()) {
            if (order.getStatus() == OrderStatusEnum.NotPay.getId()) {
                order.setStatus(OrderStatusEnum.Closed.getId());
                vipOrderService.update(order);
            }
        } else if (callbackStatus == OrderStatusEnum.PaySuccess.getId()) {
            if (order.getStatus() != OrderStatusEnum.PaySuccess.getId()) {
                order.setStatus(OrderStatusEnum.PaySuccess.getId());
                vipOrderService.update(order);
            }
        }

        Map<String, Object> ack = new HashMap<String, Object>();
        ack.put("ack", "SUCCESS");
        ack.put("bizOrderId", infoDO.getBizOrderId());
        ack.put("status", callbackStatus);
        return ResponseDO.success(ack);

    }

}
