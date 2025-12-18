package kz.rssession.apigatewayservice.config;

import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import reactor.core.publisher.Mono;

@Configuration
public class RateLimitConfig {

    @Bean
    public KeyResolver userKeyResolver() {
        return exchange -> Mono.justOrEmpty(exchange.getRequest()
                        .getHeaders()
                        .getFirst("Authorization"))
                .filter(auth -> auth.startsWith("Bearer "))
                .map(auth -> "user:" + auth.substring(7, Math.min(15, auth.length())))
                .switchIfEmpty(Mono.just("anonymous"));
    }
}

