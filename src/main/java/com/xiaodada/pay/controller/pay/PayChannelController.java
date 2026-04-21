package com.xiaodada.pay.controller.pay;

import com.xiaodada.pay.controller.BaseController;
import com.xiaodada.pay.intf.DO.PayChannelDO;
import com.xiaodada.pay.intf.DO.ResponseDO;
import com.xiaodada.pay.intf.entity.PayChannelAudit;
import com.xiaodada.pay.intf.enums.PayChannelEnum;
import com.xiaodada.pay.intf.enums.PayMethodEnum;
import com.xiaodada.pay.intf.pay.PayChannelService;
import com.xiaodada.pay.intf.pay.PayStrategy;
import com.xiaodada.pay.service.pay.PayStrategyFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

@Controller
@RequestMapping("/pay/channel")
@Slf4j
public class PayChannelController extends BaseController {

    @Resource
    private PayStrategyFactory payStrategyFactory;

    @Resource
    private PayChannelService payChannelService;

    /**
     * 旧接口：AJAX 调用，返回 JSON（保留，别动）
     * 你可以继续用于“微信/其他渠道”那种需要拿 URL 的场景。
     */
    @RequestMapping("/ajax/toPay")
    @ResponseBody
    public ResponseDO toPay(PayChannelDO channelDO, HttpServletRequest request) {
        log.info("to pay channel (ajax), channelDO={}", channelDO);

        ResponseDO expireResult = checkExpireAt(channelDO);
        if (!expireResult.isSuccess()) {
            return expireResult;
        }

        ResponseDO idempotentResult = checkAsyncInIdempotent(channelDO);
        if (!idempotentResult.isSuccess()) {
            return idempotentResult;
        }

        PayChannelEnum channelEnum = PayChannelEnum.getById(channelDO.getPayChannel());
        PayMethodEnum methodEnum = PayMethodEnum.getById(channelDO.getPayMethod());
        PayStrategy strategy = payStrategyFactory.getStrategy(channelEnum, methodEnum);
        if (strategy == null) {
            return ResponseDO.fail("不支持的支付渠道或支付方式");
        }

        String data = strategy.pay(channelDO);
        if (data == null) {
            return ResponseDO.fail("支付发起失败");
        }
        if (data.startsWith("ERROR:")) {
            return ResponseDO.fail(data.substring("ERROR:".length()));
        }
        return ResponseDO.success(data);
    }

    /**
     * 新接口：页面直跳（非 AJAX），直接返回 HTML form
     * 用于支付宝电脑网站支付：浏览器访问该接口后，会立刻跳到沙箱收银台。

     * 前端改法：把“去付款”的跳转地址指向这个接口（GET/POST 都行）。
     * 例如：/pay/channel/page/toPay?payChannel=1&payMethod=2&orderId=21&amount=298
     */
    @RequestMapping(value = "/page/toPay", produces = "text/html;charset=UTF-8")
    public void pageToPay(PayChannelDO channelDO,
                          HttpServletRequest request,
                          HttpServletResponse response) throws Exception {

        log.info("to pay channel (page/html), channelDO={}", channelDO);

        ResponseDO expireResult = checkExpireAt(channelDO);
        if (!expireResult.isSuccess()) {
            response.setCharacterEncoding("UTF-8");
            response.setContentType("text/plain;charset=UTF-8");
            response.getWriter().write(expireResult.getMsg());
            response.getWriter().flush();
            return;
        }

        ResponseDO idempotentResult = checkAsyncInIdempotent(channelDO);
        if (!idempotentResult.isSuccess()) {
            response.setCharacterEncoding("UTF-8");
            response.setContentType("text/plain;charset=UTF-8");
            response.getWriter().write(idempotentResult.getMsg());
            response.getWriter().flush();
            return;
        }

        PayChannelEnum channelEnum = PayChannelEnum.getById(channelDO.getPayChannel());
        PayMethodEnum methodEnum = PayMethodEnum.getById(channelDO.getPayMethod());
        PayStrategy strategy = payStrategyFactory.getStrategy(channelEnum, methodEnum);
        if (strategy == null) {
            response.setCharacterEncoding("UTF-8");
            response.setContentType("text/plain;charset=UTF-8");
            response.getWriter().write("不支持的支付渠道或支付方式");
            response.getWriter().flush();
            return;
        }

        String payload = strategy.pay(channelDO);
        if (payload == null) {
            response.setCharacterEncoding("UTF-8");
            response.setContentType("text/plain;charset=UTF-8");
            response.getWriter().write("支付发起失败");
            response.getWriter().flush();
            return;
        }

        // 兼容两类策略输出：
        // 1) 支付宝 pagePay 返回 form/html 片段；
        // 2) 微信等策略可能返回 URL。
        if (payload.startsWith("http://") || payload.startsWith("https://") || payload.startsWith("/")) {
            response.sendRedirect(payload);
            return;
        }

        response.setCharacterEncoding("UTF-8");
        response.setContentType("text/html;charset=UTF-8");
        response.getWriter().write(payload);
        response.getWriter().flush();
    }

    private ResponseDO checkAsyncInIdempotent(PayChannelDO channelDO) {
        PayChannelAudit asyncIn = payChannelService.loadAsyncInByEngineOrderChannelMethod(
                channelDO.getUnipayId(), channelDO.getOrderId(), channelDO.getPayChannel(), channelDO.getPayMethod());
        if (asyncIn != null) {
            log.warn("channel idempotent hit, engineId={}, orderId={}, payChannel={}, payMethod={}, asyncInId={}",
                    channelDO.getUnipayId(), channelDO.getOrderId(), channelDO.getPayChannel(),
                    channelDO.getPayMethod(), asyncIn.getId());
            return ResponseDO.fail("订单已支付，请勿重复发起支付");
        }
        return ResponseDO.success(null);
    }

    private ResponseDO checkExpireAt(PayChannelDO channelDO) {
        if (channelDO.getExpireAt() == null) {
            log.warn("channel pay missing expireAt, orderId={}, payChannel={}, payMethod={}",
                    channelDO.getOrderId(), channelDO.getPayChannel(), channelDO.getPayMethod());
            return ResponseDO.fail("支付请求缺少失效时间");
        }
        if (channelDO.getExpireAt() <= System.currentTimeMillis()) {
            log.warn("channel pay expired, orderId={}, payChannel={}, payMethod={}, expireAt={}",
                    channelDO.getOrderId(), channelDO.getPayChannel(), channelDO.getPayMethod(), channelDO.getExpireAt());
            return ResponseDO.fail("订单已过期，请重新下单");
        }
        return ResponseDO.success(null);
    }

    @GetMapping(value = "/mock/weixin", produces = "text/html;charset=UTF-8")
    public void weixinMockPage(@RequestParam("tradeNo") String tradeNo,
                               @RequestParam("orderId") int orderId,
                               HttpServletResponse response) throws IOException {
        response.setCharacterEncoding("UTF-8");
        response.setContentType("text/html;charset=UTF-8");
        response.getWriter().write("<html><body style='font-family:sans-serif;padding:24px;'>"
                + "<h2>微信支付(模拟收银台)</h2>"
                + "<p>tradeNo=" + tradeNo + "</p>"
                + "<p>orderId=" + orderId + "</p>"
                + "<p>该页面用于本地模拟微信 H5 支付，不依赖真实商户资质。</p>"
                + "<p><a href='/pay/notify/weixin/mock/success?tradeNo=" + tradeNo + "&orderId=" + orderId + "' "
                + "style='display:inline-block;padding:10px 16px;background:#07C160;color:#fff;text-decoration:none;border-radius:6px;'>"
                + "模拟支付成功</a></p>"
                + "<p><a href='/pay/order/success/" + orderId + "' "
                + "style='display:inline-block;padding:10px 16px;background:#f3f3f3;color:#333;text-decoration:none;border-radius:6px;'>"
                + "返回支付结果页</a></p>"
                + "<p>若不点击“模拟支付成功”，主动查单会返回 WAITING。</p>"
                + "</body></html>");
        response.getWriter().flush();
    }
}
