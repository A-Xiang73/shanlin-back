package com.ruoyi.common.core.redis;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Component;

/**
 * 本地轻量版缓存工具类。
 *
 * 原系统这里通过 Spring Data Redis 读写外部 Redis。简易本地版已停用 Redis 服务，
 * 但保留 RedisCache 这个入口，避免登录、验证码、字典、参数缓存等业务代码大面积改动。
 *
 * @author ruoyi
 **/
@SuppressWarnings(value = { "unchecked", "rawtypes" })
@Component
public class RedisCache
{
    private static final long NO_EXPIRE = -1L;

    private final Map<String, CacheValue> cache = new ConcurrentHashMap<>();

    private static class CacheValue
    {
        private final Object value;
        private volatile long expireAtMillis;

        CacheValue(Object value, long expireAtMillis)
        {
            this.value = value;
            this.expireAtMillis = expireAtMillis;
        }

        boolean isExpired()
        {
            return expireAtMillis != NO_EXPIRE && System.currentTimeMillis() >= expireAtMillis;
        }
    }

    public <T> void setCacheObject(final String key, final T value)
    {
        cache.put(key, new CacheValue(value, NO_EXPIRE));
    }

    public <T> void setCacheObject(final String key, final T value, final Integer timeout, final TimeUnit timeUnit)
    {
        cache.put(key, new CacheValue(value, toExpireAtMillis(timeout, timeUnit)));
    }

    public boolean expire(final String key, final long timeout)
    {
        return expire(key, timeout, TimeUnit.SECONDS);
    }

    public boolean expire(final String key, final long timeout, final TimeUnit unit)
    {
        CacheValue value = getLiveValue(key);
        if (value == null)
        {
            return false;
        }
        value.expireAtMillis = toExpireAtMillis(timeout, unit);
        return true;
    }

    public long getExpire(final String key)
    {
        CacheValue value = getLiveValue(key);
        if (value == null)
        {
            return -2L;
        }
        if (value.expireAtMillis == NO_EXPIRE)
        {
            return -1L;
        }
        return Math.max(0L, TimeUnit.MILLISECONDS.toSeconds(value.expireAtMillis - System.currentTimeMillis()));
    }

    public Boolean hasKey(String key)
    {
        return getLiveValue(key) != null;
    }

    public <T> T getCacheObject(final String key)
    {
        CacheValue value = getLiveValue(key);
        return value == null ? null : (T) value.value;
    }

    public boolean deleteObject(final String key)
    {
        return cache.remove(key) != null;
    }

    public boolean deleteObject(final Collection collection)
    {
        boolean deleted = false;
        if (collection != null)
        {
            for (Object key : collection)
            {
                deleted = cache.remove(String.valueOf(key)) != null || deleted;
            }
        }
        return deleted;
    }

    public <T> long setCacheList(final String key, final List<T> dataList)
    {
        List<T> list = dataList == null ? Collections.emptyList() : new ArrayList<>(dataList);
        cache.put(key, new CacheValue(list, NO_EXPIRE));
        return list.size();
    }

    public <T> List<T> getCacheList(final String key)
    {
        Object value = getCacheObject(key);
        if (value instanceof List)
        {
            return new ArrayList<>((List<T>) value);
        }
        return Collections.emptyList();
    }

    public <T> Set<T> setCacheSet(final String key, final Set<T> dataSet)
    {
        Set<T> set = dataSet == null ? Collections.emptySet() : new HashSet<>(dataSet);
        cache.put(key, new CacheValue(set, NO_EXPIRE));
        return set;
    }

    public <T> Set<T> getCacheSet(final String key)
    {
        Object value = getCacheObject(key);
        if (value instanceof Set)
        {
            return new HashSet<>((Set<T>) value);
        }
        return Collections.emptySet();
    }

    public <T> void setCacheMap(final String key, final Map<String, T> dataMap)
    {
        if (dataMap != null)
        {
            cache.put(key, new CacheValue(new ConcurrentHashMap<>(dataMap), NO_EXPIRE));
        }
    }

    public <T> Map<String, T> getCacheMap(final String key)
    {
        Object value = getCacheObject(key);
        if (value instanceof Map)
        {
            return new HashMap<>((Map<String, T>) value);
        }
        return Collections.emptyMap();
    }

    public <T> void setCacheMapValue(final String key, final String hKey, final T value)
    {
        Map<String, Object> map = getOrCreateMap(key);
        map.put(hKey, value);
    }

    public <T> T getCacheMapValue(final String key, final String hKey)
    {
        Object value = getCacheObject(key);
        if (value instanceof Map)
        {
            return (T) ((Map) value).get(hKey);
        }
        return null;
    }

    public <T> List<T> getMultiCacheMapValue(final String key, final Collection<Object> hKeys)
    {
        List<T> values = new ArrayList<>();
        if (hKeys != null)
        {
            for (Object hKey : hKeys)
            {
                values.add(getCacheMapValue(key, String.valueOf(hKey)));
            }
        }
        return values;
    }

    public boolean deleteCacheMapValue(final String key, final String hKey)
    {
        Object value = getCacheObject(key);
        if (value instanceof Map)
        {
            return ((Map) value).remove(hKey) != null;
        }
        return false;
    }

    public Collection<String> keys(final String pattern)
    {
        clearExpired();
        Set<String> keys = new HashSet<>();
        String regex = wildcardToRegex(pattern);
        for (String key : cache.keySet())
        {
            if (key.matches(regex))
            {
                keys.add(key);
            }
        }
        return keys;
    }

    public int size()
    {
        clearExpired();
        return cache.size();
    }

    private long toExpireAtMillis(long timeout, TimeUnit unit)
    {
        if (timeout <= 0)
        {
            return System.currentTimeMillis();
        }
        return System.currentTimeMillis() + unit.toMillis(timeout);
    }

    private CacheValue getLiveValue(String key)
    {
        CacheValue value = cache.get(key);
        if (value != null && value.isExpired())
        {
            cache.remove(key);
            return null;
        }
        return value;
    }

    private void clearExpired()
    {
        for (String key : new ArrayList<>(cache.keySet()))
        {
            getLiveValue(key);
        }
    }

    private Map<String, Object> getOrCreateMap(String key)
    {
        CacheValue value = getLiveValue(key);
        if (value != null && value.value instanceof Map)
        {
            return (Map<String, Object>) value.value;
        }
        Map<String, Object> map = new ConcurrentHashMap<>();
        cache.put(key, new CacheValue(map, NO_EXPIRE));
        return map;
    }

    private String wildcardToRegex(String pattern)
    {
        if (pattern == null || pattern.length() == 0)
        {
            return ".*";
        }
        StringBuilder regex = new StringBuilder();
        for (int i = 0; i < pattern.length(); i++)
        {
            char c = pattern.charAt(i);
            if (c == '*')
            {
                regex.append(".*");
            }
            else if (c == '?')
            {
                regex.append('.');
            }
            else
            {
                if ("\\.[]{}()+-^$|".indexOf(c) >= 0)
                {
                    regex.append('\\');
                }
                regex.append(c);
            }
        }
        return regex.toString();
    }
}
