package kz.rssession.apigatewayservice.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.ServerAuthenticationEntryPoint;
import org.springframework.security.web.server.authorization.ServerAccessDeniedHandler;
import org.springframework.security.web.server.util.matcher.ServerWebExchangeMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}")
    private String issuerUri;

    /**
     * Первый фильтр для публичных путей - БЕЗ OAuth2 Resource Server
     * Этот фильтр обрабатывает только публичные пути и не требует аутентификации
     */
    @Bean
    @Order(1)
    public SecurityWebFilterChain publicSecurityWebFilterChain(ServerHttpSecurity http) {
        log.info("Configuring public security filter chain (no OAuth2)");

        return http
                .securityMatcher(exchange -> {
                    String path = exchange.getRequest().getURI().getPath();
                    boolean isPublic = path.startsWith("/actuator") ||
                            path.startsWith("/api/users") ||
                            path.startsWith("/api/auth");

                    if (isPublic) {
                        log.info("Public path matched: {} - using public security filter chain", path);
                    }

                    return isPublic ? ServerWebExchangeMatcher.MatchResult.match()
                            : ServerWebExchangeMatcher.MatchResult.notMatch();
                })
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .authorizeExchange(exchanges -> {
                    log.info("Public security filter chain: all exchanges permitted");
                    exchanges.anyExchange().permitAll();
                })
                .build();
    }

    /**
     * Второй фильтр для защищенных путей - С OAuth2 Resource Server
     * Этот фильтр обрабатывает только защищенные пути и требует JWT токен
     */
    @Bean
    @Order(2)
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        log.info("Configuring security filter chain for gateway service");

        return http
                .securityMatcher(exchange -> {
                    String path = exchange.getRequest().getURI().getPath();
                    boolean isPublic = path.startsWith("/actuator") ||
                            path.startsWith("/api/users") ||
                            path.startsWith("/api/auth");

                    if (!isPublic) {
                        log.info("Protected path matched: {} - using secured security filter chain", path);
                    }

                    return !isPublic ? ServerWebExchangeMatcher.MatchResult.match()
                            : ServerWebExchangeMatcher.MatchResult.notMatch();
                })
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .authorizeExchange(exchanges -> exchanges
                        .anyExchange().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt
                                .jwtDecoder(jwtDecoder())
                                .jwtAuthenticationConverter(jwtAuthenticationConverter())
                        )
                )
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(authenticationEntryPoint())
                        .accessDeniedHandler(accessDeniedHandler())
                )
                .build();
    }

    @Bean
    public ReactiveJwtDecoder jwtDecoder() {
        log.info("Configuring JWT decoder for issuer: {}", issuerUri);
        return NimbusReactiveJwtDecoder.withIssuerLocation(issuerUri).build();
    }

    @Bean
    public Converter<Jwt, Mono<AbstractAuthenticationToken>> jwtAuthenticationConverter() {
        log.info("Configuring JWT authentication converter with role mapping");

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Set<GrantedAuthority> authorities = new HashSet<>();

            try {
                if (jwt.hasClaim("realm_access")) {
                    Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
                    if (realmAccess != null && realmAccess.containsKey("roles")) {
                        @SuppressWarnings("unchecked")
                        List<String> roles = (List<String>) realmAccess.get("roles");
                        if (roles != null) {
                            authorities.addAll(roles.stream()
                                    .map(role -> new SimpleGrantedAuthority("ROLE_" + role.toUpperCase()))
                                    .collect(Collectors.toSet()));
                        }
                    }
                }

                if (jwt.hasClaim("resource_access")) {
                    Map<String, Object> resourceAccess = jwt.getClaimAsMap("resource_access");
                    if (resourceAccess != null) {
                        resourceAccess.forEach((clientId, clientData) -> {
                            if (clientData instanceof Map) {
                                @SuppressWarnings("unchecked")
                                Map<String, Object> clientRoles = (Map<String, Object>) clientData;
                                if (clientRoles.containsKey("roles")) {
                                    @SuppressWarnings("unchecked")
                                    List<String> roles = (List<String>) clientRoles.get("roles");
                                    if (roles != null) {
                                        authorities.addAll(roles.stream()
                                                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.toUpperCase()))
                                                .collect(Collectors.toSet()));
                                    }
                                }
                            }
                        });
                    }
                }

                if (jwt.hasClaim("scope")) {
                    String scope = jwt.getClaimAsString("scope");
                    if (scope != null) {
                        authorities.addAll(Stream.of(scope.split(" "))
                                .map(scopeItem -> new SimpleGrantedAuthority("SCOPE_" + scopeItem))
                                .collect(Collectors.toSet()));
                    }
                }

                if (authorities.isEmpty()) {
                    log.debug("No roles found in JWT token for user: {}, adding ROLE_USER", jwt.getSubject());
                    authorities.add(new SimpleGrantedAuthority("ROLE_USER"));
                }

                log.debug("Extracted authorities for user {}: {}", jwt.getSubject(), authorities);

            } catch (Exception e) {
                log.error("Error extracting authorities from JWT token", e);
                authorities.add(new SimpleGrantedAuthority("ROLE_USER"));
            }

            return authorities;
        });

        return new ReactiveJwtAuthenticationConverterAdapter(converter);
    }

    @Bean
    public ServerAuthenticationEntryPoint authenticationEntryPoint() {
        return (exchange, ex) -> {
            ServerHttpRequest request = exchange.getRequest();
            ServerHttpResponse response = exchange.getResponse();
            String path = request.getURI().getPath();

            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            response.getHeaders().add("Content-Type", "application/json");

            String errorBody = "{\"error\":\"Unauthorized\",\"message\":\"Authentication required\",\"status\":401,\"path\":\"" + path + "\"}";
            return response.writeWith(Mono.just(response.bufferFactory()
                    .wrap(errorBody.getBytes(StandardCharsets.UTF_8))));
        };
    }

    /**
     * Обработчик ошибок доступа - возвращает 403 Forbidden
     */
    @Bean
    public ServerAccessDeniedHandler accessDeniedHandler() {
        return (exchange, ex) -> {
            ServerHttpRequest request = exchange.getRequest();
            ServerHttpResponse response = exchange.getResponse();
            String path = request.getURI().getPath();

            response.setStatusCode(HttpStatus.FORBIDDEN);
            response.getHeaders().add("Content-Type", "application/json");

            String errorBody = "{\"error\":\"Forbidden\",\"message\":\"Access denied\",\"status\":403,\"path\":\"" + path + "\"}";
            return response.writeWith(Mono.just(response.bufferFactory()
                    .wrap(errorBody.getBytes(StandardCharsets.UTF_8))));
        };
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        log.info("Configuring CORS for gateway service");

        CorsConfiguration configuration = new CorsConfiguration();

        configuration.setAllowedOrigins(List.of("*"));

        configuration.setAllowedMethods(Arrays.asList(
                "GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"
        ));

        configuration.setAllowedHeaders(Arrays.asList(
                "Authorization",
                "Content-Type",
                "X-Requested-With",
                "Accept",
                "Origin",
                "Cookie"
        ));
        configuration.setExposedHeaders(Arrays.asList(
                "Authorization",
                "Content-Type",
                "X-Requested-With",
                "X-User-Id",
                "X-Correlation-ID"
        ));

        configuration.setAllowCredentials(false);

        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);

        return source;
    }
}
