package com.xiaodada.pay.intf.constants;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class RedisConstant {

    public static String hostName;
    public static int port;
    public static String auth;
    public static String envName;

    @Value("${redis.ip:127.0.0.1}")
    public void setHostName(String hostName) {
        RedisConstant.hostName = hostName;
    }

    @Value("${redis.port:6379}")
    public void setPort(int port) {
        RedisConstant.port = port;
    }

    @Value("${redis.auth:}")
    public void setAuth(String auth) {
        RedisConstant.auth = auth;
    }

    @Value("${redis.envName:dev}")
    public void setEnvName(String envName) {
        RedisConstant.envName = envName;
    }
}
