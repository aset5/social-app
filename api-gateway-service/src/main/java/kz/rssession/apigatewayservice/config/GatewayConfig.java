package kz.rssession.apigatewayservice.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayConfig {

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                // Auth Routes
                .route("auth-register", r -> r
                        .path("/api/auth/register")
                        .filters(f -> f.rewritePath("/api/auth/register", "/api/users"))
                        .uri("http://localhost:8085"))

                .route("auth-login", r -> r
                        .path("/api/auth/login")
                        .filters(f -> f.rewritePath("/api/auth/login", "/api/users/login"))
                        .uri("http://localhost:8085"))

                // User Service Routes
                .route("user-service", r -> r
                        .path("/api/users/**")
                        .uri("http://localhost:8085"))
                
                // Profile Service Routes
                .route("profile-service", r -> r
                        .path("/api/profiles/**")
                        .uri("http://localhost:8082"))
                
                // Post Service Routes
                .route("post-service", r -> r
                        .path("/api/posts/**", "/api/comments/**", "/api/likes/**")
                        .uri("http://localhost:8082"))
                
                // Storage Service Routes
                .route("storage-service", r -> r
                        .path("/api/storage/**", "/api/files/**")
                        .uri("http://localhost:8083"))
                
                // Notification Service Routes
                .route("notification-service", r -> r
                        .path("/api/notifications/**")
                        .uri("http://localhost:8084"))
                
                .build();
    }
}



