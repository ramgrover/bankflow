package com.bankflow.gateway.config;

import com.bankflow.gateway.security.JwtAuthenticationFilter;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import reactor.core.publisher.Mono;

import java.util.Objects;

/**
 * Resolves the bucket key for the Redis-backed RequestRateLimiter filter:
 * authenticated requests are limited per user, anonymous ones per client IP.
 */
@Configuration
public class RateLimitConfig {

    @Bean
    public KeyResolver userKeyResolver() {
        return exchange -> {
            String userId = exchange.getRequest().getHeaders()
                    .getFirst(JwtAuthenticationFilter.USER_ID_HEADER);
            if (userId != null) {
                return Mono.just("user:" + userId);
            }
            String ip = Objects.requireNonNull(exchange.getRequest().getRemoteAddress())
                    .getAddress().getHostAddress();
            return Mono.just("ip:" + ip);
        };
    }
}
