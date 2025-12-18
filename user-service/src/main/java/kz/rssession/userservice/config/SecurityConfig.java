package kz.rssession.userservice.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Slf4j
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> {
                    log.info("Configuring authorization rules");
                    auth
                            .requestMatchers("/api/users", "/api/users/login", "/api/users/refresh").permitAll()
                            .requestMatchers("/api/users/{userId}").permitAll()
                            .requestMatchers("/api/auth/**").permitAll()
                            .requestMatchers("/actuator/**").permitAll()

                            .requestMatchers("/api/users/follows/followers/**").permitAll()
                            .requestMatchers("/api/users/follows/following/**").permitAll()
                            .requestMatchers("/api/users/follows/stats/**").permitAll()
                            .requestMatchers("/api/users/follows/mutual/**").permitAll()

                            .requestMatchers("/api/users/follows/**").authenticated()
                            .anyRequest().authenticated();
                })
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> {
                            log.info("OAuth2 Resource Server JWT configuration enabled");
                        })
                );

        log.info("SecurityFilterChain configured successfully with OAuth2 Resource Server");
        return http.build();
    }
}


