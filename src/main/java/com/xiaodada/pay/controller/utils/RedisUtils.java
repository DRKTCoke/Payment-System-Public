package com.xiaodada.pay.controller.utils;

import com.xiaodada.pay.intf.constants.RedisConstant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;
import redis.clients.jedis.SetParams;

public class RedisUtils {

    private static final Logger log = LoggerFactory.getLogger(RedisUtils.class);

    private static volatile JedisPool jedisPool;

    private RedisUtils() {}

    private static JedisPool getPool() {
        if (jedisPool != null) {
            return jedisPool;
        }

        synchronized (RedisUtils.class) {
            if (jedisPool != null) {
                return jedisPool;
            }

            JedisPoolConfig config = new JedisPoolConfig();
            config.setMaxTotal(1024);
            config.setMaxIdle(200);
            config.setMinIdle(0);
            config.setMaxWaitMillis(10_000);

            String host = RedisConstant.hostName;
            int port = RedisConstant.port;
            int timeoutMs = 10_000;
            String password = RedisConstant.auth;

            if (password == null || password.trim().isEmpty()) {
                jedisPool = new JedisPool(config, host, port, timeoutMs);
            } else {
                jedisPool = new JedisPool(config, host, port, timeoutMs, password);
            }

            return jedisPool;
        }
    }

    public static Jedis getJedis() {
        return getPool().getResource();
    }

    public static void close(Jedis jedis) {
        if (jedis != null) {
            try {
                jedis.close();
            } catch (Exception e) {
                log.warn("failed to close jedis", e);
            }
        }
    }

    public static String get(String key) {
        try (Jedis jedis = getJedis()) {
            return jedis.get(key);
        }
    }

    public static String set(String key, String value, int seconds) {
        try (Jedis jedis = getJedis()) {
            String ret = jedis.set(key, value);
            if (seconds > 0) {
                jedis.expire(key, seconds);
            }
            return ret;
        }
    }

    public static boolean setNxEx(String key, String value, int seconds) {
        try (Jedis jedis = getJedis()) {
            SetParams params = new SetParams().nx().ex(seconds);
            String ret = jedis.set(key, value, params);
            return "OK".equals(ret);
        }
    }

    public static long del(String key) {
        try (Jedis jedis = getJedis()) {
            return jedis.del(key);
        }
    }
}
