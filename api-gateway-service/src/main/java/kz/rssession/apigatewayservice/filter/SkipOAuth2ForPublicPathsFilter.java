package kz.rssession.apigatewayservice.filter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Фильтр, который добавляет заголовок для публичных путей,
 * чтобы SecurityConfig знал, что нужно пропустить OAuth2 валидацию
 */
@Slf4j
@Component
public class SkipOAuth2ForPublicPathsFilter implements GlobalFilter, Ordered {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();
        String method = exchange.getRequest().getMethod().toString();
        
        log.info("Gateway filter processing request: {} {}", method, path);

        if (isPublicPath(path)) {
            log.info("Public path detected: {}, request will be forwarded to downstream service", path);
            ServerHttpRequest modifiedRequest = exchange.getRequest().mutate()
                    .header("X-Skip-OAuth2", "true")
                    .build();
            return chain.filter(exchange.mutate().request(modifiedRequest).build())
                    .doOnSuccess(v -> log.info("Request {} {} successfully forwarded to downstream service", method, path))
                    .doOnError(e -> {
                        log.error("========================================");
                        log.error("Error forwarding request {} {} to downstream service", method, path);
                        log.error("Error type: {}", e.getClass().getName());
                        log.error("Error message: {}", e.getMessage());
                        log.error("Stack trace:", e);
                        log.error("========================================");
                    });
        }
        
        log.info("Protected path detected: {}, request will be processed with OAuth2", path);
        return chain.filter(exchange)
                .doOnSuccess(v -> log.info("Request {} {} successfully processed", method, path))
                .doOnError(e -> log.error("Error processing request {} {}: {}", method, path, e.getMessage(), e));
    }

    private boolean isPublicPath(String path) {
        return path.startsWith("/actuator") ||
               path.startsWith("/api/users") ||
               path.startsWith("/api/auth");
    }

    @Override
    public int getOrder() {
        return -200;
    }
}

