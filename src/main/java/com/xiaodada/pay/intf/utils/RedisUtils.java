package com.xiaodada.pay.intf.utils;

import com.xiaodada.pay.intf.constants.RedisConstant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;
import redis.clients.jedis.params.SetParams;

@Component
public class RedisUtils {

    private static final Logger log = LoggerFactory.getLogger(RedisUtils.class);
    private static final String DEFAULT_HOST = "127.0.0.1";
    private static final int DEFAULT_PORT = 6379;

    private final RedisConstant redisConstant;
    private volatile JedisPool jedisPool;

    public RedisUtils(RedisConstant redisConstant) {
        this.redisConstant = redisConstant;
    }

    private JedisPool getPool() {
        if (jedisPool != null) {
            return jedisPool;
        }

        synchronized (this) {
            if (jedisPool != null) {
                return jedisPool;
            }

            // 连接池参数来自配置文件，便于按机器资源调整
            JedisPoolConfig config = new JedisPoolConfig();
            config.setMaxTotal(redisConstant.getMaxTotal());
            config.setMaxIdle(redisConstant.getMaxIdle());
            config.setMinIdle(redisConstant.getMinIdle());
            config.setMaxWaitMillis(redisConstant.getMaxWaitMillis());

            // host/port 来自配置文件；缺失时做兜底
            String host = redisConstant.getIp();
            int port = redisConstant.getPort();
            int timeoutMs = redisConstant.getTimeoutMs();
            String password = redisConstant.getAuth();

            if (host == null || host.trim().isEmpty()) {
                host = DEFAULT_HOST;
            }
            if (port <= 0) {
                port = DEFAULT_PORT;
            }

            if (password == null || password.trim().isEmpty()) {
                jedisPool = new JedisPool(config, host, port, timeoutMs);
            } else {
                jedisPool = new JedisPool(config, host, port, timeoutMs, password);
            }

            return jedisPool;
        }
    }

    /**
     * 仅给需要手动操作 Jedis 的场景使用；常用场景建议用 get/set 等封装方法。
     */
    public Jedis getJedis() {
        return getPool().getResource();
    }

    /**
     * 仅用于 getJedis() 外部调用场景。
     */
    public void close(Jedis jedis) {
        if (jedis != null) {
            try {
                jedis.close();
            } catch (Exception e) {
                log.warn("failed to close jedis", e);
            }
        }
    }

    public String get(String key) {
        try (Jedis jedis = getJedis()) {
            return jedis.get(key);
        }
    }

    public String set(String key, String value, int seconds) {
        try (Jedis jedis = getJedis()) {
            String ret = jedis.set(key, value);
            if (seconds > 0) {
                jedis.expire(key, seconds);
            }
            return ret;
        }
    }

    public boolean setNxEx(String key, String value, int seconds) {
        try (Jedis jedis = getJedis()) {
            SetParams params = new SetParams().nx().ex(seconds);
            String ret = jedis.set(key, value, params);
            return "OK".equals(ret);
        }
    }

    public long del(String key) {
        try (Jedis jedis = getJedis()) {
            return jedis.del(key);
        }
    }
}
