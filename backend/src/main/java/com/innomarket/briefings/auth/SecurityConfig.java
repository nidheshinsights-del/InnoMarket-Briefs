package com.innomarket.briefings.auth;

import com.innomarket.briefings.config.LocalEnv;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
public class SecurityConfig {

    private final CognitoJwtValidator jwtValidator;

    public SecurityConfig(
        CognitoJwtValidator jwtValidator
    ) {
        this.jwtValidator =
            jwtValidator;
    }

    @Bean
    public CognitoAuthenticationFilter
    cognitoAuthenticationFilter() {
        return new CognitoAuthenticationFilter(
            jwtValidator
        );
    }

    @Bean
    public AuthenticationEntryPoint
    authenticationEntryPoint() {
        return (
            request,
            response,
            authException
        ) -> {
            response.setStatus(
                HttpServletResponse.SC_UNAUTHORIZED
            );

            response.setContentType(
                "application/json"
            );

            response.setCharacterEncoding(
                "UTF-8"
            );

            response.getWriter().write(
                "{\"status\":401," +
                "\"error\":\"UNAUTHORIZED\"," +
                "\"message\":\"Authentication required\"}"
            );
        };
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration configuration =
            new CorsConfiguration();

        configuration.setAllowedOrigins(
            allowedOrigins()
        );

        configuration.setAllowedMethods(
            List.of(
                "GET",
                "POST",
                "PUT",
                "PATCH",
                "DELETE",
                "OPTIONS"
            )
        );

        configuration.setAllowedHeaders(
            List.of(
                "Authorization",
                "Content-Type"
            )
        );

        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source =
            new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration(
            "/api/**",
            configuration
        );

        return source;
    }

    /**
     * Comma-separated list of allowed browser origins
     * (CORS_ALLOWED_ORIGINS). Empty by default: no cross-origin access
     * unless explicitly configured.
     */
    private List<String> allowedOrigins() {

        String value =
            LocalEnv.get("CORS_ALLOWED_ORIGINS");

        if (value == null || value.isBlank()) {
            return List.of();
        }

        return Arrays.stream(value.split(","))
            .map(String::trim)
            .filter(origin -> !origin.isEmpty())
            .toList();
    }

    @Bean
    public SecurityFilterChain
    securityFilterChain(
        HttpSecurity http
    ) throws Exception {

        http
            .csrf(
                csrf -> csrf.disable()
            )

            .cors(
                Customizer.withDefaults()
            )

            .formLogin(
                form -> form.disable()
            )

            .httpBasic(
                basic -> basic.disable()
            )

            .logout(
                logout -> logout.disable()
            )

            .sessionManagement(
                session ->
                    session.sessionCreationPolicy(
                        SessionCreationPolicy.STATELESS
                    )
            )

            .exceptionHandling(
                exception ->
                    exception.authenticationEntryPoint(
                        authenticationEntryPoint()
                    )
            )

            .authorizeHttpRequests(
                auth -> auth

                    .requestMatchers(
                        "/actuator/health"
                    )
                    .permitAll()

                    .requestMatchers(
                        "/error"
                    )
                    .permitAll()

                    .requestMatchers(
                        "/api/payments/webhook"
                    )
                    .permitAll()

                    .requestMatchers(
                        "/api/**"
                    )
                    .authenticated()

                    .anyRequest()
                    .denyAll()
            )

            .addFilterBefore(
                cognitoAuthenticationFilter(),
                UsernamePasswordAuthenticationFilter.class
            );

        return http.build();
    }
}
