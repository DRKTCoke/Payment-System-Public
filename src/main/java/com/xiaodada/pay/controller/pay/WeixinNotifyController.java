package com.xiaodada.pay.controller.pay;

import com.xiaodada.pay.controller.BaseController;
import com.xiaodada.pay.controller.utils.IPUtil;
import com.xiaodada.pay.intf.DO.PayCallbackDO;
import com.xiaodada.pay.intf.entity.PayChannelAudit;
import com.xiaodada.pay.intf.enums.OrderStatusEnum;
import com.xiaodada.pay.intf.enums.PaySourceEnum;
import com.xiaodada.pay.intf.pay.PayChannelService;
import com.xiaodada.pay.intf.pay.PayEngineService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

@Controller
@RequestMapping("/pay/notify")
@Slf4j
public class WeixinNotifyController extends BaseController {

    @Resource
    private PayChannelService payChannelService;
    @Resource
    private PayEngineService payEngineService;

    @PostMapping("/weixin")
    @ResponseBody
    public ResponseEntity<String> notify(HttpServletRequest request) {
        log.info("weixin mock notify endpoint hit without local simulation payload");
        return fail("MOCK_ENDPOINT_USE_LOCAL_SIMULATION", HttpStatus.BAD_REQUEST);
    }

    @GetMapping("/weixin/mock/success")
    public String mockSuccess(@RequestParam("tradeNo") String tradeNo,
                              @RequestParam("orderId") int orderId,
                              HttpServletRequest request) {
        boolean ok = processMockSuccess(tradeNo, IPUtil.getRequestIP(request));
        if (!ok) {
            return "redirect:/pay/order/success/" + orderId;
        }
        return "redirect:/pay/order/success/" + orderId;
    }

    @PostMapping("/weixin/mock/success")
    @ResponseBody
    public ResponseEntity<String> mockSuccessJson(@RequestParam("tradeNo") String tradeNo,
                                                  HttpServletRequest request) {
        boolean ok = processMockSuccess(tradeNo, IPUtil.getRequestIP(request));
        if (!ok) {
            return fail("MOCK_NOTIFY_FAIL", HttpStatus.INTERNAL_SERVER_ERROR);
        }
        return ResponseEntity.ok("{\"code\":\"SUCCESS\",\"message\":\"mock notify success\"}");
    }

    private boolean processMockSuccess(String tradeNo, String requestIp) {
        if (StringUtils.isBlank(tradeNo)) {
            log.error("weixin mock success missing tradeNo");
            return false;
        }

        PayChannelAudit already = payChannelService.loadByTradeNoAndSource(tradeNo, PaySourceEnum.AsynIn);
        if (already != null) {
            log.info("weixin mock success idempotent hit, tradeNo={}", tradeNo);
            return true;
        }

        PayChannelAudit auditOut = payChannelService.loadByTradeNoAndSource(tradeNo, PaySourceEnum.Out);
        if (auditOut == null) {
            log.warn("weixin mock success out audit not found, tradeNo={}", tradeNo);
            return false;
        }

        PayChannelAudit inAudit = new PayChannelAudit();
        inAudit.setUserId(auditOut.getUserId());
        inAudit.setOrderId(auditOut.getOrderId());
        inAudit.setPayChannel(auditOut.getPayChannel());
        inAudit.setPayMethod(auditOut.getPayMethod());
        inAudit.setPayAmount(auditOut.getPayAmount());
        inAudit.setEngineId(auditOut.getEngineId());
        inAudit.setTradeNo(tradeNo);
        inAudit.setPartnerId(auditOut.getPartnerId());
        inAudit.setOutTradeNo(tradeNo);
        inAudit.setSource(PaySourceEnum.AsynIn.getId());
        inAudit.setUserIp(StringUtils.defaultIfEmpty(requestIp, "127.0.0.1"));
        inAudit.setMsg("success");
        inAudit.setStatus(auditOut.getStatus());

        try {
            payChannelService.insert(inAudit);
        } catch (Exception e) {
            PayChannelAudit duplicate = payChannelService.loadByTradeNoAndSource(tradeNo, PaySourceEnum.AsynIn);
            if (duplicate == null) {
                log.error("insert weixin mock AsynIn failed, tradeNo={}", tradeNo, e);
                return false;
            }
        }

        if (auditOut.getEngineId() > 0) {
            try {
                com.xiaodada.pay.intf.entity.PayEngine engine = payEngineService.loadById(auditOut.getEngineId());
                if (engine != null && engine.getStatus() == OrderStatusEnum.PaySuccess.getId()) {
                    log.warn("weixin mock duplicate-success candidate detected, tradeNo={}, orderId={}, engineId={}",
                            tradeNo, auditOut.getOrderId(), auditOut.getEngineId());
                }
            } catch (Exception e) {
                log.error("check weixin mock duplicate-success candidate failed, tradeNo={}, engineId={}",
                        tradeNo, auditOut.getEngineId(), e);
            }
        }

        PayCallbackDO callbackDO = new PayCallbackDO();
        callbackDO.setOrderId(auditOut.getOrderId());
        callbackDO.setKeyId(auditOut.getEngineId());
        callbackDO.setPayed(true);

        try {
            boolean ok = payEngineService.orderCallback(callbackDO);
            log.info("weixin mock payEngine callback result={}, tradeNo={}, orderId={}, engineId={}",
                    ok, tradeNo, auditOut.getOrderId(), auditOut.getEngineId());
            return ok;
        } catch (Exception e) {
            log.error("weixin mock payEngine callback exception, tradeNo={}, orderId={}, engineId={}",
                    tradeNo, auditOut.getOrderId(), auditOut.getEngineId(), e);
            return false;
        }
    }

    private ResponseEntity<String> fail(String message, HttpStatus status) {
        return ResponseEntity.status(status)
                .body("{\"code\":\"FAIL\",\"message\":\"" + message + "\"}");
    }
}
