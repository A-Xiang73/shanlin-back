package com.ruoyi.framework.config;

import org.springframework.context.annotation.Configuration;

/**
 * Redis 配置占位。
 *
 * 本地轻量版已停用 Redis，缓存入口改为
 * com.ruoyi.common.core.redis.RedisCache 的进程内存实现。
 *
 * 原系统此文件包含：
 * 1. RedisTemplate<Object, Object> Bean
 * 2. Redis 限流 Lua 脚本 Bean
 *
 * 为避免本地项目启动时依赖 Redis 服务，上述 Bean 已注释停用。
 *
 * @author ruoyi
 */
@Configuration
public class RedisConfig
{
}
