package com.ruoyi.framework.aspectj;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import com.ruoyi.common.annotation.RateLimiter;
import com.ruoyi.common.enums.LimitType;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.ip.IpUtils;

/**
 * 限流处理。
 *
 * 原系统通过 Redis + Lua 脚本做分布式限流。本地轻量版停用 Redis 后，
 * 这里改为单机内存窗口计数，保留 @RateLimiter 的使用方式。
 *
 * @author ruoyi
 */
@Aspect
@Component
public class RateLimiterAspect
{
    private static final Logger log = LoggerFactory.getLogger(RateLimiterAspect.class);

    private final Map<String, CounterWindow> counters = new ConcurrentHashMap<>();

    private static class CounterWindow
    {
        private long windowStartMillis;
        private int count;

        CounterWindow(long windowStartMillis)
        {
            this.windowStartMillis = windowStartMillis;
        }

        synchronized int increase(int seconds)
        {
            long now = System.currentTimeMillis();
            long windowMillis = seconds * 1000L;
            if (now - windowStartMillis >= windowMillis)
            {
                windowStartMillis = now;
                count = 0;
            }
            return ++count;
        }
    }

    @Before("@annotation(rateLimiter)")
    public void doBefore(JoinPoint point, RateLimiter rateLimiter) throws Throwable
    {
        int time = rateLimiter.time();
        int count = rateLimiter.count();
        String combineKey = getCombineKey(rateLimiter, point);

        try
        {
            CounterWindow window = counters.computeIfAbsent(combineKey, key -> new CounterWindow(System.currentTimeMillis()));
            int number = window.increase(time);
            if (number > count)
            {
                throw new ServiceException("访问过于频繁，请稍候再试");
            }
            log.info("限制请求'{}',当前请求'{}',缓存key'{}'", count, number, combineKey);
        }
        catch (ServiceException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            throw new RuntimeException("服务器限流异常，请稍候再试");
        }
    }

    public String getCombineKey(RateLimiter rateLimiter, JoinPoint point)
    {
        StringBuffer stringBuffer = new StringBuffer(rateLimiter.key());
        if (rateLimiter.limitType() == LimitType.IP)
        {
            stringBuffer.append(IpUtils.getIpAddr()).append("-");
        }
        MethodSignature signature = (MethodSignature) point.getSignature();
        Method method = signature.getMethod();
        Class<?> targetClass = method.getDeclaringClass();
        stringBuffer.append(targetClass.getName()).append("-").append(method.getName());
        return stringBuffer.toString();
    }
}
