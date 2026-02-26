package com.xiaodada.pay.task;

import com.xiaodada.pay.intf.utils.JsonUtils;

import java.util.Map;

public class BizCallbackAckHelper {

    private BizCallbackAckHelper() {
    }

    public static boolean isSuccessAck(String responseBody) {
        if (responseBody == null) {
            return false;
        }
        String trimmed = responseBody.trim();
        if (trimmed.length() == 0) {
            return false;
        }
        if ("true".equalsIgnoreCase(trimmed)) {
            return true;
        }

        Map resp = JsonUtils.convert(trimmed);
        if (resp == null || resp.isEmpty()) {
            return false;
        }

        Object success = resp.get("success");
        if (success instanceof Boolean && ((Boolean) success)) {
            return true;
        }
        if (success != null && "true".equalsIgnoreCase(String.valueOf(success))) {
            return true;
        }

        Object ack = resp.get("ack");
        if (ack != null) {
            String ackStr = String.valueOf(ack);
            if ("SUCCESS".equalsIgnoreCase(ackStr) || "OK".equalsIgnoreCase(ackStr) || "true".equalsIgnoreCase(ackStr)) {
                return true;
            }
        }

        Object code = resp.get("code");
        if (code != null) {
            String codeStr = String.valueOf(code);
            if ("0".equals(codeStr) || "SUCCESS".equalsIgnoreCase(codeStr)) {
                return true;
            }
        }

        return false;
    }
}
