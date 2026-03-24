package org.example.walletservice.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;

/**
 * Конфигурация кэширования.
 * Включает поддержку аннотаций @Cacheable, @CacheEvict, @CachePut.
 */
@Configuration
@EnableCaching
public class CacheConfig {
}
