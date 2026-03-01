package com.xiaodada.pay.controller.pay;

import com.alipay.api.internal.util.AlipaySignature;
import com.xiaodada.pay.config.AlipayProperties;
import com.xiaodada.pay.controller.BaseController;
import com.xiaodada.pay.controller.utils.IPUtil;
import com.xiaodada.pay.intf.utils.RedisUtils;
import com.xiaodada.pay.intf.DO.PayCallbackDO;
import com.xiaodada.pay.intf.entity.PayChannelAudit;
import com.xiaodada.pay.intf.enums.OrderStatusEnum;
import com.xiaodada.pay.intf.enums.PaySourceEnum;
import com.xiaodada.pay.intf.constants.RedisConstant;
import com.xiaodada.pay.intf.pay.PayChannelService;
import com.xiaodada.pay.intf.pay.PayEngineService;
import com.xiaodada.pay.intf.utils.HttpClientUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

@Controller
@RequestMapping("/pay/notify")
@Slf4j
public class AlipayNotifyController extends BaseController {

    @Resource
    private PayChannelService payChannelService;
    @Resource
    private PayEngineService payEngineService;
    @Resource
    private AlipayProperties alipayProperties;
    @Resource
    private RedisConstant redisConstant;
    @Resource
    private RedisUtils redisUtils;

    @PostMapping("/alipay")
    @ResponseBody
    public String notify(HttpServletRequest request, HttpServletResponse response) {
        log.info("alipay notify");

        // 1) 接收参数
        Map<String, String> params = getRequestMap(request.getParameterMap());

        // 商户订单号（你系统 tradeNo）
        String tradeNo = params.get("out_trade_no");
        // 支付宝交易号
        String outTradeNo = params.get("trade_no");
        // 状态
        String status = params.get("trade_status");

        // 金额（OpenAPI 一般是 total_amount；老 MAPI 是 total_fee）
        String amountStr = params.get("total_amount");
        if (StringUtils.isBlank(amountStr)) {
            amountStr = params.get("total_fee"); // 兼容兜底（不想兼容就删掉）
        }

        // 2) 基础校验（缺关键参数直接记录并 SUCCESS，避免重试风暴）
        if (StringUtils.isBlank(tradeNo)) {
            log.error("notify missing out_trade_no, paramsKeys={}", params.keySet());
            return SUCCESS;
        }
        if (StringUtils.isBlank(outTradeNo)) {
            log.error("notify missing trade_no, tradeNo={}, paramsKeys={}", tradeNo, params.keySet());
            return SUCCESS;
        }
        if (StringUtils.isBlank(status)) {
            log.error("notify missing trade_status, tradeNo={}, paramsKeys={}", tradeNo, params.keySet());
            return SUCCESS;
        }
        if (!StringUtils.equalsIgnoreCase(status, "TRADE_SUCCESS") && !StringUtils.equalsIgnoreCase(status, "TRADE_FINISHED")) {
            log.info("notify ignored, tradeNo={}, status={}", tradeNo, status);
            return SUCCESS;
        }
        if (StringUtils.isBlank(amountStr)) {
            log.error("notify missing amount, tradeNo={}, paramsKeys={}", tradeNo, params.keySet());
            return SUCCESS;
        }

        BigDecimal amount;
        try {
            amount = new BigDecimal(amountStr);
        } catch (Exception e) {
            log.error("notify amount parse error, tradeNo={}, amountStr={}", tradeNo, amountStr, e);
            return SUCCESS;
        }

        // 3) 验签（正式回调必须验签，验签失败才 FAIL）
        boolean signOk;
        try {
            signOk = AlipaySignature.rsaCheckV1(
                    params,
                    alipayProperties.getAlipayPublicKey(),
                    alipayProperties.getCharset(),
                    alipayProperties.getSignType()
            );
        } catch (Exception e) {
            log.error("notify verify exception, tradeNo={}", tradeNo, e);
            return FAIL;
        }
        if (!signOk) {
            log.warn("notify sign invalid, tradeNo={}, sign={}", tradeNo, params.get("sign"));
            return FAIL;
        }

        // 校验商户ID
        String appId = params.get("app_id");
        String cfgAppId = alipayProperties.getAppId();
        if (StringUtils.isNotBlank(cfgAppId)) {
            if (!StringUtils.equals(appId, cfgAppId)) {
                log.error("notify app_id mismatch, tradeNo={}, appId={}, expect={}", tradeNo, appId, cfgAppId);
                return FAIL; // 更合理
            }
        }


        // 4) 幂等：AsynIn 已存在就直接 SUCCESS
        PayChannelAudit already = payChannelService.loadByTradeNoAndSource(tradeNo, PaySourceEnum.AsynIn);
        if (already != null) {
            log.info("notify idempotent hit, tradeNo={}", tradeNo);
            return SUCCESS;
        }

        // Redis 10s幂等锁
        String lockKey = String.format("pay:notify:alipay:%s:%s", redisConstant.getEnvName(), tradeNo);
        boolean lockOk = true;
        try {
            lockOk = redisUtils.setNxEx(lockKey, "1", 10);
            log.info("redis host={}, port={}, env={}", redisConstant.getIp(), redisConstant.getPort(), redisConstant.getEnvName());
            log.info("notify try lock, lockkey={}, tradeNo={}", lockKey, tradeNo);
        } catch (Exception e) {
            // Redis异常时失败放开，避免回调链路因缓存抖动返回500并触发重试风暴
            log.error("notify lock exception, tradeNo={}, lockKey={}", tradeNo, lockKey, e);
        }
        if (!lockOk) {
            log.info("notify lock hit, tradeNo={}, lockKey={}", tradeNo, lockKey);

            // 4.1 抢锁失败的线程再查一次 AsynIn
            PayChannelAudit again = payChannelService.loadByTradeNoAndSource(tradeNo, PaySourceEnum.AsynIn);
            if (again != null) {
                log.info("notify idempotent hit after lock fail, tradeNo={}", tradeNo);
                return SUCCESS;
            }

            // 4.2 没查到，说明“可能”占用锁的线程未处理完 or 处理失败，返回 FAIL 触发支付宝后续重试（分钟级）
            log.warn("notify lock fail but AsynIn not found, tradeNo={}, return FAIL to retry", tradeNo);
            return FAIL;
        }


        // 5) 查 Out 流水（你系统发起支付时的那笔）
        PayChannelAudit auditOut = payChannelService.loadByTradeNoAndSource(tradeNo, PaySourceEnum.Out);
        if (auditOut == null) {
            // 找不到 Out，说明不是你系统发出的订单 or 数据异常，但别让支付宝重试
            log.warn("auditOut not found, tradeNo={}", tradeNo);
            return SUCCESS;
        }

        // 6) 金额校验：不一致记录错误并 SUCCESS（重试不会变一致）
        if (auditOut.getPayAmount() == null) {
            log.error("auditOut payAmount is null, tradeNo={}, auditOut={}", tradeNo, auditOut);
            return SUCCESS;
        }
        if (auditOut.getPayAmount().compareTo(amount) != 0) {
            log.error("amount mismatch, tradeNo={}, notifyAmount={}, dbAmount={}",
                    tradeNo, amount, auditOut.getPayAmount());
            return SUCCESS;
        }

        // 7) 插入 AsynIn 流水（不要复用/修改 auditOut 对象）
        PayChannelAudit in = new PayChannelAudit();
        in.setUserId(auditOut.getUserId());
        in.setOrderId(auditOut.getOrderId());
        in.setPayChannel(auditOut.getPayChannel());
        in.setPayMethod(auditOut.getPayMethod());
        in.setPayAmount(auditOut.getPayAmount());
        in.setEngineId(auditOut.getEngineId());
        in.setTradeNo(tradeNo);
        in.setPartnerId(auditOut.getPartnerId());
        in.setOutTradeNo(outTradeNo);
        in.setSource(PaySourceEnum.AsynIn.getId());
        in.setUserIp(IPUtil.getRequestIP(request));
        in.setMsg("success");
        in.setStatus(auditOut.getStatus());

        try {
            payChannelService.insert(in);
        } catch (Exception e) {
            // 插入失败：你想让支付宝重试就 FAIL；不想就 SUCCESS
            // 建议：FAIL，让支付宝再通知一次（前提是数据库不是长期故障）
            log.error("insert AsynIn failed, tradeNo={}", tradeNo, e);
            return FAIL;
        }

        if (auditOut.getEngineId() > 0) {
            try {
                com.xiaodada.pay.intf.entity.PayEngine engine = payEngineService.loadById(auditOut.getEngineId());
                if (engine != null
                        && engine.getStatus() == OrderStatusEnum.PaySuccess.getId()) {
                    // 兜底切入点：后续可在这里补齐“重复成功自动退款”流程。
                    log.warn("duplicate-success candidate detected, tradeNo={}, orderId={}, engineId={}",
                            tradeNo, auditOut.getOrderId(), auditOut.getEngineId());
                }
            } catch (Exception e) {
                log.error("check duplicate-success candidate failed, tradeNo={}, engineId={}", tradeNo, auditOut.getEngineId(), e);
            }
        }

        // 8) 回调引擎域
        PayCallbackDO callbackDO = new PayCallbackDO();
        callbackDO.setOrderId(auditOut.getOrderId());
        callbackDO.setKeyId(auditOut.getEngineId());
        callbackDO.setPayed(true);

        try {
            boolean ok = payEngineService.orderCallback(callbackDO);
            log.info("payEngine callback result={}, tradeNo={}, orderId={}, engineId={}",
                    ok, tradeNo, auditOut.getOrderId(), auditOut.getEngineId());

            // 对支付宝：只要验签过且我们处理过/已落库，就 SUCCESS（避免重试风暴）
            return SUCCESS;
        } catch (Exception e) {
            // 回调失败：记录错误，仍返回 SUCCESS，后续靠补偿任务/主动查单修复
            log.error("payEngine callback exception, tradeNo={}, orderId={}, engineId={}",
                    tradeNo, auditOut.getOrderId(), auditOut.getEngineId(), e);
            return SUCCESS;
        }
    }

    public Map<String, String> getRequestMap(Map<String, String[]> parameterMap) {
        Iterator<String> iter = parameterMap.keySet().iterator();
        Map<String, String> tempMap = new HashMap<>();
        while (iter.hasNext()) {
            String key = iter.next();
            Object value = parameterMap.get(key);
            if (value != null && value.getClass().isArray()) {
                Object[] objs = (Object[]) value;
                if (objs.length > 0) {
                    tempMap.put(key, String.valueOf(objs[0]));
                }
            } else if (value != null) {
                tempMap.put(key, String.valueOf(value));
            }
        }
        return tempMap;
    }



//四个域 相邻3个地方的 定时3任务补充
    // 虚拟测试方法 main执行
    public static void main(String[] args) {
        Map<String, String> map = new HashMap<>();
        map.put("total_amount", "298");
        map.put("out_trade_no", "20260108115532117298");
        map.put("trade_no", "test");
        map.put("buyer_id", "28");
        map.put("use_coupon", "N");
        map.put("notify_time", "2016-03-10 18:01:47");
        map.put("subject", "订单号:1");
        map.put("sign_type", "RSA");
        map.put("is_total_fee_adjust", "N") ;
        map.put("notify_type", "trade_status_sync");
        map.put("gmt_payment", "2016-03-10 18:01:46");
        map.put("trade_status", "TRADE_SUCCESS");
        map.put("discount", "0.00");
        map.put("sign", "da913f731836df2c4df46eb3edd49767");
        map.put("buyer_email", "15996213405");
        map.put("gmt_create", "2016-03-10 18:01:42");
        map.put("price", "30");
        map.put("quantity", "1");
        map.put("seller_id", "1320328101");
        map.put("notify_id", "61c8ce2e99c1419d3474099cb6e40dakee");
        map.put("seller_email", "liuwei@ijiangke.com");
        map.put("payment_type", "1");

        String ret = HttpClientUtils.executePostHttpClient("http://127.0.0.1:8080/pay/notify/alipay", map, "utf-8");
        System.out.println(ret);
    }




}
