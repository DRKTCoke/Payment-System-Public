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
import com.xiaodada.pay.intf.DO.PaymentStatusQueryResultDO;
import com.xiaodada.pay.intf.DO.ResponseDO;
import com.xiaodada.pay.intf.VipOrderService;
import com.xiaodada.pay.intf.entity.PayOrder;
import com.xiaodada.pay.intf.entity.VipOrder;
import com.xiaodada.pay.intf.enums.BizEnum;
import com.xiaodada.pay.intf.enums.OrderStatusEnum;
import com.xiaodada.pay.intf.enums.PlatformEnum;
import com.xiaodada.pay.intf.pay.PayOrderService;
import com.xiaodada.pay.intf.pay.PaymentStatusQueryService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;


@Controller
@RequestMapping("/pay/order")
@Slf4j
public class PayOrderController extends BaseController{

    @Resource
    private PayOrderService payOrderService;

    @Resource
    private VipOrderService vipOrderService;
    @Resource
    private PaymentStatusQueryService paymentStatusQueryService;


    @RequestMapping("/create")
    @ResponseBody
    //TODO 组合支付  特定业务的特定渠道优惠  【】
    //extra_params={"typeid":33,"card":"中国银行信用卡", "bizID":6 ,{"totalAmount":30,"discountAoumt":5}}
    public ResponseDO toPay(PayOrder order, HttpServletRequest request) throws Exception {
        log.info("to pay order ,order = :" + order);
        // 约定：业务方只传 bizId + bizOrderId 作为业务标识；支付中心主键 id 自生成并对业务侧透明
        // 1 校验参数
        String ret = verifyParams(order);
        if(!StringUtils.equals(ret, SUCCESS)){
            return ResponseDO.fail(ret);
        }

        // 2 判断一下 是否存在老订单，通过bizID bizOrderId -》PayOrder
        // 3 PayOrder == null -> insert ; ！= null, 直接返回payOrderId
        // 以业务键做幂等映射（bizId + bizOrderId），而非业务侧传 payOrderId
        PayOrder tempOrder = payOrderService.loadByBizIdAndBizOrderId(BizEnum.getById(order.getBizId()), order.getBizOrderId());
        //3 更新金额
        if(tempOrder != null){
            if(tempOrder.getStatus() == OrderStatusEnum.PaySuccess.getId()){
                return ResponseDO.fail("订单已支付");
            }
            if(tempOrder.getAmount().compareTo(order.getAmount()) !=0){
                tempOrder.setAmount(order.getAmount());
                payOrderService.update(tempOrder);
            }
            return ResponseDO.success(tempOrder.getId());
        }
        //4 不存在，就插入
        payOrderService.insert(order);
        //5 返回payOrderId
        return ResponseDO.success(order.getId()) ;

        //组合支付 payOrder -> 子表（记录为主） -》事务（）

        //分单支付 -》子表（50） -》 事务

    }


    @GetMapping("/{orderId}")
    public String toPay(@PathVariable int orderId , Model model, HttpServletRequest request) throws Exception {
        log.info("to pay vip order" );
        if(orderId <=0 ){
            return "redirect:/";
        }

        PayOrder payOrder = payOrderService.loadById(orderId);

        //如果是null，或者是订单状态不是未支付
        return "redirect:/pay/unipay/" + orderId;

    }

    @GetMapping("/success/{orderId}")
    public String paySuccess(@PathVariable int orderId, Model model) {
        if (orderId <= 0) return "redirect:/";

        PayOrder payOrder = payOrderService.loadById(orderId);
        if (payOrder == null) return "redirect:/";

        model.addAttribute("order", payOrder);
        model.addAttribute("statusId", payOrder.getStatus());
        model.addAttribute("status", OrderStatusEnum.getById(payOrder.getStatus()).getName());

        boolean canJumpToBizDetail = payOrder.getStatus() == OrderStatusEnum.PaySuccess.getId()
                && payOrder.getBizId() == BizEnum.VIP.getId();
        model.addAttribute("canJumpToBizDetail", canJumpToBizDetail);
        if (canJumpToBizDetail) {
            VipOrder vipOrder = vipOrderService.loadById(payOrder.getBizOrderId());
            if (vipOrder != null) {
                model.addAttribute("bizDetailUrl", "/vip/order/detail/" + vipOrder.getId());
            }
        }


        // 你先随便返回一个页面，别再 404
        return "paySuccess";
    }

    @PostMapping("/query-status")
    @ResponseBody
    public ResponseDO queryStatus(int orderId, HttpServletRequest request) throws Exception {
        if (orderId <= 0) {
            return ResponseDO.fail("订单参数错误");
        }

        PayOrder order = payOrderService.loadById(orderId);
        if (order == null) {
            return ResponseDO.fail("订单不存在");
        }

        int userId = UserUtils.dealuser(DOMAIN, request);
        if (userId == 0) {
            return ResponseDO.fail("请先登录");
        }
        if (order.getUserId() > 0 && userId != order.getUserId()) {
            return ResponseDO.fail("无权查询该订单");
        }

        try {
            PaymentStatusQueryResultDO resultDO = paymentStatusQueryService
                    .queryAndReconcileByOrderId(orderId, "user-manual");
            Map<String, Object> data = new HashMap<String, Object>();
            if (resultDO != null) {
                data.put("orderId", resultDO.getOrderId());
                data.put("localStatus", resultDO.getLocalStatus());
                data.put("localStatusName", resultDO.getLocalStatusName());
                data.put("reconciled", resultDO.isReconciled());
                data.put("queryConclusion", resultDO.getQueryConclusion());
                data.put("message", resultDO.getMessage());
            } else {
                data.put("orderId", orderId);
                data.put("localStatus", order.getStatus());
                data.put("localStatusName", OrderStatusEnum.getById(order.getStatus()) == null ? "UNKNOWN"
                        : OrderStatusEnum.getById(order.getStatus()).getName());
                data.put("reconciled", false);
                data.put("queryConclusion", null);
                data.put("message", "查询结果为空，请稍后重试");
            }
            return ResponseDO.success(data);
        } catch (Exception e) {
            log.error("manual query status failed, orderId={}, userId={}", orderId, userId, e);
            return ResponseDO.fail("查询支付状态失败，请稍后重试");
        }
    }


    private String verifyParams(PayOrder order){
        if(order == null){
            log.warn("");
            return "订单异常";
        }

        // 业务方不可传支付中心主键，支付中心主键由系统生成
        if (order.getId() > 0) {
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
