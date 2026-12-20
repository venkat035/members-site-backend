package com.members.app;

import java.util.List;
import java.util.Arrays;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class SecurityConfig {

  @Bean
  SecurityFilterChain chain(HttpSecurity http, JwtFilter jwtFilter,
                            @Value("${spring.h2.console.enabled:false}") boolean h2ConsoleEnabled) throws Exception {
    http.csrf(c -> c.disable())
        .cors(Customizer.withDefaults())
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
        .authorizeHttpRequests(a -> a
            .requestMatchers(org.springframework.http.HttpMethod.OPTIONS, "/**").permitAll()
            .requestMatchers("/api/auth/signup", "/api/auth/login", "/api/auth/forgot-password",
              "/api/auth/reset-password", "/api/public/**", "/api/sections", "/api/sections/published").permitAll()
            .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
            .requestMatchers("/h2-console/**").permitAll()
            .requestMatchers("/uploads/**").permitAll()
            .requestMatchers("/api/admin/**", "/api/wallet/admin/**", "/api/transfers/admin/**",
              "/api/bank-accounts/admin/**", "/api/withdrawals/admin/**", "/api/sections/admin/**").hasRole("ADMIN")
            .requestMatchers("/api/wallet/**", "/api/transfers/**", "/api/bank-accounts/**", "/api/withdrawals/**").authenticated()
            .anyRequest().authenticated())
        .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
    if (h2ConsoleEnabled) {
      http.headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()));
    }
    return http.build();
  }

  @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

  @Bean
  CorsConfigurationSource corsConfigurationSource(@Value("${app.cors.origin}") String origin) {
    var c = new CorsConfiguration();
    List<String> allowedOrigins = Arrays.stream(origin.split(","))
        .map(String::trim)
        .map(s -> s.replaceAll("/+$", ""))
        .filter(s -> !s.isEmpty())
        .toList();
    if (allowedOrigins.isEmpty()) {
      allowedOrigins = List.of("http://localhost:5173");
    }
    c.setAllowedOriginPatterns(allowedOrigins);
    c.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
    c.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));
    c.setAllowCredentials(true);
    c.setMaxAge(3600L);
    var src = new UrlBasedCorsConfigurationSource();
    src.registerCorsConfiguration("/api/**", c);
    src.registerCorsConfiguration("/actuator/**", c);
    return src;
  }
}