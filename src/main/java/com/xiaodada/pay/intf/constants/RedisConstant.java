package com.xiaodada.pay.intf.constants;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "redis")
public class RedisConstant {

    /** Redis 地址（从 application.properties 读取） */
    private String ip;
    /** Redis 端口（从 application.properties 读取） */
    private Integer port;
    /** Redis 密码（可为空） */
    private String auth;
    /** 环境标识（用于生成锁 key） */
    private String envName;
    /** 连接池最大连接数 */
    private int maxTotal;
    /** 连接池最大空闲数 */
    private int maxIdle;
    /** 连接池最小空闲数 */
    private int minIdle;
    /** 连接池最大等待毫秒 */
    private int maxWaitMillis;
    /** 连接超时时间毫秒 */
    private int timeoutMs;
}
