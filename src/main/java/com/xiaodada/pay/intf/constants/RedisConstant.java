package com.xiaodada.pay.intf.constants;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "redis")
public class RedisConstant {

    /**
     * 配置示例：
     * redis.ip=127.0.0.1
     * redis.port=6379
     * redis.auth=xxx
     * redis.envName=dev
     * redis.maxIdle=200
     * redis.maxWaitTime=10000
     * redis.timeOut=10000
     */
    private String ip;
    private Integer port;
    private String auth;

    /**
     * dev 环境可选择不初始化（你原代码是 dev 不连 redis）
     */
    private String envName = "dev";

    private Integer maxIdle = 200;
    private Integer maxWaitTime = 10000;
    private Integer timeOut = 10000;
}