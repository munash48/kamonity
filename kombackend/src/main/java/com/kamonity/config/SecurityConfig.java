package com.kamonity.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import com.kamonity.service.AuthService;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    @Bean PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder(12);}
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, @Value("${SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI:}") String issuer, AuthService authService) throws Exception {
        http.csrf(csrf -> csrf.disable()).cors(cors -> {})
            .exceptionHandling(errors -> errors.authenticationEntryPoint((request,response,exception) -> response.sendError(org.springframework.http.HttpStatus.UNAUTHORIZED.value())))
            .authorizeHttpRequests(auth -> {
                auth.requestMatchers("/api/v1/admin/dashboard/reports/**","/api/v1/admin/dashboard/adverts/**").authenticated();
                auth.requestMatchers("/api/v1/spaces/**").authenticated();
                auth.requestMatchers("/api/v1/admin/**").hasRole("ADMIN");
                auth.requestMatchers("/api/v1/auth/login","/api/v1/auth/register","/api/v1/auth/test-users/bootstrap").permitAll();
                auth.requestMatchers(HttpMethod.POST,"/api/v1/auth/logout","/api/v1/auth/password/change","/api/v1/auth/me/profile").authenticated();
                auth.requestMatchers(HttpMethod.POST,"/api/v1/module-suggestions").authenticated();
                auth.requestMatchers(HttpMethod.GET,"/api/v1/auth/me").authenticated();
                auth.requestMatchers(HttpMethod.POST,"/api/v1/posts","/api/v1/posts/*/vote","/api/v1/posts/*/comments","/api/v1/posts/*/share","/api/v1/posts/*/report","/api/v1/invitations/**","/api/v1/media/upload","/api/v1/media/*/view","/api/v1/media/*/like","/api/v1/media/*/share","/api/v1/media/*/comments","/api/v1/media/*/report","/api/v1/media/*/comments/*/report","/api/v1/media-comments/*","/api/v1/adverts/mine","/api/v1/groups/**","/api/v1/group-replies/**","/api/v1/events/**","/api/v1/conversations/**").authenticated();
                auth.requestMatchers(HttpMethod.PATCH,"/api/v1/groups/**","/api/v1/group-replies/**","/api/v1/events/**").authenticated();
                auth.requestMatchers(HttpMethod.DELETE,"/api/v1/groups/**","/api/v1/group-replies/**","/api/v1/events/**","/api/v1/media/*","/api/v1/media/*/like","/api/v1/media-comments/*").authenticated();
                auth.requestMatchers(HttpMethod.PUT,"/api/v1/group-replies/**","/api/v1/events/**","/api/v1/media/*/like").authenticated();
                auth.requestMatchers(HttpMethod.GET,"/api/v1/events/**","/api/v1/groups/*/members").authenticated();
                auth.requestMatchers(HttpMethod.PUT,"/api/v1/users/*/settings","/api/v1/users/*/follows/*","/api/v1/adverts/mine/*").authenticated();
                auth.requestMatchers("/api/v1/renting/**").authenticated();
                auth.requestMatchers(HttpMethod.DELETE,"/api/v1/adverts/mine/*").authenticated();
                auth.requestMatchers("/api/v1/auth/**").permitAll();
                auth.requestMatchers("/api/v1/**", "/ws/**").permitAll().anyRequest().permitAll();
            })
            .headers(headers -> headers.contentSecurityPolicy(csp -> csp.policyDirectives("default-src 'self'; frame-ancestors 'none'; object-src 'none'; base-uri 'self'")));
        if (!issuer.isBlank()) http.oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())));
        else http.addFilterBefore(new LocalSessionAuthenticationFilter(authService), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter scopes = new JwtGrantedAuthoritiesConverter();
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            var granted = new java.util.ArrayList<>(scopes.convert(jwt));
            Object roles = jwt.getClaims().get("roles");
            if (roles instanceof Iterable<?> iterable) for (Object role : iterable) {
                String value = String.valueOf(role);
                granted.add(new org.springframework.security.core.authority.SimpleGrantedAuthority(value.startsWith("ROLE_") ? value : "ROLE_" + value));
            }
            return granted;
        });
        return converter;
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of("http://localhost:5173", "http://127.0.0.1:5173"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-Viewer-Session"));
        config.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
