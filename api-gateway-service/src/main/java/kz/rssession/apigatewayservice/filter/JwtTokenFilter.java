package kz.rssession.apigatewayservice.filter;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Component
public class JwtTokenFilter implements GlobalFilter, Ordered {

    private static final String USER_ID_HEADER = "X-User-Id";
    private static final String SUBJECT_CLAIM = "sub";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        return ReactiveSecurityContextHolder.getContext()
                .cast(SecurityContext.class)
                .map(SecurityContext::getAuthentication)
                .filter(Authentication::isAuthenticated)
                .cast(Authentication.class)
                .filter(auth -> auth.getPrincipal() instanceof Jwt || auth instanceof JwtAuthenticationToken)
                .map(auth -> {
                    Jwt jwt;
                    if (auth instanceof JwtAuthenticationToken) {
                        jwt = ((JwtAuthenticationToken) auth).getToken();
                    } else if (auth.getPrincipal() instanceof Jwt) {
                        jwt = (Jwt) auth.getPrincipal();
                    } else {
                        return exchange;
                    }
                    
                    ServerHttpRequest request = exchange.getRequest();
                    
                    String subject = jwt.getClaimAsString(SUBJECT_CLAIM);
                    if (subject != null) {
                        try {
                            UUID userId = UUID.fromString(subject);
                            ServerHttpRequest modifiedRequest = request.mutate()
                                    .header(USER_ID_HEADER, userId.toString())
                                    .build();
                            return exchange.mutate().request(modifiedRequest).build();
                        } catch (IllegalArgumentException e) {
                            // If subject is not a valid UUID, try to extract from other claims
                            String userId = jwt.getClaimAsString("userId");
                            if (userId != null) {
                                ServerHttpRequest modifiedRequest = request.mutate()
                                        .header(USER_ID_HEADER, userId)
                                        .build();
                                return exchange.mutate().request(modifiedRequest).build();
                            }
                        }
                    }
                    return exchange;
                })
                .switchIfEmpty(Mono.just(exchange))
                .flatMap(chain::filter);
    }

    @Override
    public int getOrder() {
        return -100;
    }
}

