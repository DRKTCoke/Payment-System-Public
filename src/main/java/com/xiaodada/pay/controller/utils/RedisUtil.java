package com.xiaodada.pay.controller.utils;

import com.xiaodada.pay.intf.constants.RedisConstant;
import com.xiaodada.pay.intf.utils.JsonUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import redis.clients.jedis.*;
import redis.clients.jedis.params.SetParams;

import javax.annotation.PostConstruct;
import java.util.List;

@Component
@Slf4j
public class RedisUtil {

    private final RedisConstant redisConstant;
    private JedisPool pool;

    public RedisUtil(RedisConstant redisConstant) {
        this.redisConstant = redisConstant;
    }

    // redis过期时间(秒)
    public static final int EXRP_ONE_MINITE = 60;
    public static final int EXRP_ONE_HOUR = 60 * 60;
    public static final int EXRP_ONE_DAY = 60 * 60 * 24;
    public static final int EXRP_ONE_MONTH = 60 * 60 * 24 * 30;

    @PostConstruct
    public void init() {
        try {
            // 你原逻辑：dev 不连
            if (StringUtils.equalsIgnoreCase(redisConstant.getEnvName(), "dev")) {
                log.warn("RedisUtils init skipped because envName=dev");
                return;
            }

            if (StringUtils.isBlank(redisConstant.getIp()) || redisConstant.getPort() == null) {
                log.warn("RedisUtils init skipped because redis.ip/redis.port not set");
                return;
            }

            JedisPoolConfig config = new JedisPoolConfig();
            config.setMaxIdle(redisConstant.getMaxIdle());
            config.setMaxWaitMillis(redisConstant.getMaxWaitMillis());
            config.setTestOnBorrow(true);

            String auth = redisConstant.getAuth();
            int timeout = redisConstant.getTimeoutMs();

            if (StringUtils.isBlank(auth)) {
                pool = new JedisPool(config, redisConstant.getIp(), redisConstant.getPort(), timeout);
            } else {
                pool = new JedisPool(config, redisConstant.getIp(), redisConstant.getPort(), timeout, auth);
            }

            log.info("RedisUtils init OK: {}:{}", redisConstant.getIp(), redisConstant.getPort());
        } catch (Exception e) {
            log.error("RedisUtils init failed", e);
        }
    }

    private Jedis getJedisOrThrow() {
        if (pool == null) {
            throw new IllegalStateException("JedisPool not initialized. Check redis.* config and envName.");
        }
        return pool.getResource();
    }

    /** set Object（依赖你项目里的 JsonUtils/JsonUtil） */
    public boolean set(String key, Object obj, int seconds) {
        // 这里按你项目实际的 JSON 工具改：
        String value = JsonUtils.toStr(obj);

        try (Jedis jedis = getJedisOrThrow()) {
            String code = jedis.set(key, value);
            if ("OK".equalsIgnoreCase(code)) {
                jedis.expire(key, seconds);
                return true;
            }
            return false;
        } catch (Exception e) {
            log.error("redis set(Object) error, key={}", key, e);
            return false;
        }
    }

    public boolean set(String key, String value, int seconds) {
        try (Jedis jedis = getJedisOrThrow()) {
            String code = jedis.set(key, value);
            if ("OK".equalsIgnoreCase(code)) {
                jedis.expire(key, seconds);
                return true;
            }
            return false;
        } catch (Exception e) {
            log.error("redis set(String) error, key={}", key, e);
            return false;
        }
    }

    public boolean remove(String key) {
        try (Jedis jedis = getJedisOrThrow()) {
            Long code = jedis.del(key);
            return code != null && code >= 1;
        } catch (Exception e) {
            log.error("redis remove error, key={}", key, e);
            return false;
        }
    }

    public String get(String key) {
        try (Jedis jedis = getJedisOrThrow()) {
            return jedis.get(key);
        } catch (Exception e) {
            log.error("redis get error, key={}", key, e);
            return null;
        }
    }

    public <T> T get(String key, Class<T> clazz) {
        try (Jedis jedis = getJedisOrThrow()) {
            String value = jedis.get(key);
            // return JsonUtils.convert(value, clazz);
            return (T) JsonUtils.convert(value, clazz);
        } catch (Exception e) {
            log.error("redis get(Class) error, key={}", key, e);
            return null;
        }
    }

    public <T> List<T> getList(String key, Class<T> clazz) {
        try (Jedis jedis = getJedisOrThrow()) {
            String value = jedis.get(key);
            // return JsonUtils.toList(value, clazz);
            return JsonUtils.toList(value, clazz);
        } catch (Exception e) {
            log.error("redis getList error, key={}", key, e);
            return null;
        }
    }

    /** 原子锁：NX + EX */
    public boolean tryLock(String key, int seconds) {
        try (Jedis jedis = getJedisOrThrow()) {
            String result = jedis.set(key, "1", SetParams.setParams().nx().ex(seconds));
            return "OK".equalsIgnoreCase(result);
        } catch (Exception e) {
            log.error("tryLock error, key={}", key, e);
            return false;
        }
    }

    /** Lua 执行 */
    public Object eval(String script, List<String> keys, List<String> args) {
        try (Jedis jedis = getJedisOrThrow()) {
            return jedis.eval(script, keys, args);
        }
    }
}
