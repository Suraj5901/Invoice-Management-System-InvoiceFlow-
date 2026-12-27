package com.ims.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ims.security.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final UserDetailsService userDetailsService;
    private final ObjectMapper objectMapper;

    @Value("${app.cors.allowed-origins:http://localhost:4200}")
    private String allowedOrigins;

    // Swagger and H2 are accessible only when explicitly enabled.
    @Value("${app.security.docs-enabled:false}")
    private boolean docsEnabled;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(headers ->
                        headers.frameOptions(HeadersConfigurer.FrameOptionsConfig::sameOrigin))
                .authorizeHttpRequests(auth -> {

                    // Public endpoints
                    auth.requestMatchers(
                            "/api/auth/login",
                            "/api/health"
                    ).permitAll();

                    // Development-only endpoints
                    if (docsEnabled) {
                        auth.requestMatchers(
                                "/v3/api-docs/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/h2-console/**"
                        ).permitAll();
                    }

                    // Business management: SUPER_ADMIN only
                    auth.requestMatchers("/api/businesses/**")
                            .hasRole("SUPER_ADMIN");

                    // User management: SUPER_ADMIN and BUSINESS_ADMIN
                    auth.requestMatchers("/api/users/**")
                            .hasAnyRole("SUPER_ADMIN", "BUSINESS_ADMIN");

                    // Reports
                    auth.requestMatchers("/api/reports/**")
                            .hasAnyRole("SUPER_ADMIN", "BUSINESS_ADMIN");

                    // Settings
                    auth.requestMatchers(HttpMethod.PUT, "/api/settings/**")
                            .hasAnyRole("SUPER_ADMIN", "BUSINESS_ADMIN");

                    // Product write operations
                    auth.requestMatchers(HttpMethod.POST, "/api/products/**")
                            .hasAnyRole("SUPER_ADMIN", "BUSINESS_ADMIN");

                    auth.requestMatchers(HttpMethod.PUT, "/api/products/**")
                            .hasAnyRole("SUPER_ADMIN", "BUSINESS_ADMIN");

                    auth.requestMatchers(HttpMethod.PATCH, "/api/products/**")
                            .hasAnyRole("SUPER_ADMIN", "BUSINESS_ADMIN");

                    auth.requestMatchers(HttpMethod.DELETE, "/api/products/**")
                            .hasAnyRole("SUPER_ADMIN", "BUSINESS_ADMIN");

                    // Destructive operations
                    auth.requestMatchers(HttpMethod.DELETE, "/api/customers/**")
                            .hasAnyRole("SUPER_ADMIN", "BUSINESS_ADMIN");

                    auth.requestMatchers(HttpMethod.POST, "/api/invoices/*/cancel")
                            .hasAnyRole("SUPER_ADMIN", "BUSINESS_ADMIN");

                    auth.requestMatchers(HttpMethod.DELETE, "/api/invoices/**")
                            .hasAnyRole("SUPER_ADMIN", "BUSINESS_ADMIN");

                    auth.requestMatchers(HttpMethod.DELETE, "/api/payments/**")
                            .hasAnyRole("SUPER_ADMIN", "BUSINESS_ADMIN");

                    // Everything else requires authentication
                    auth.anyRequest().authenticated();
                })
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((req, res, authEx) -> {
                            res.setStatus(HttpStatus.UNAUTHORIZED.value());
                            res.setContentType(MediaType.APPLICATION_JSON_VALUE);

                            objectMapper.writeValue(res.getWriter(), Map.of(
                                    "timestamp", LocalDateTime.now().toString(),
                                    "status", 401,
                                    "error", "Unauthorized",
                                    "message", "Authentication required. Please log in."
                            ));
                        })
                        .accessDeniedHandler((req, res, deniedEx) -> {
                            res.setStatus(HttpStatus.FORBIDDEN.value());
                            res.setContentType(MediaType.APPLICATION_JSON_VALUE);

                            objectMapper.writeValue(res.getWriter(), Map.of(
                                    "timestamp", LocalDateTime.now().toString(),
                                    "status", 403,
                                    "error", "Forbidden",
                                    "message", "You do not have permission to access this resource."
                            ));
                        })
                )
                .authenticationProvider(authenticationProvider())
                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();

        List<String> origins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();

        config.setAllowedOrigins(origins);
        config.setAllowedMethods(
                List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
        );
        config.setAllowedHeaders(
                List.of("Authorization", "Content-Type", "Accept")
        );
        config.setExposedHeaders(List.of("Content-Disposition"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", config);

        return source;
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration config
    ) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }
}
