package com.payflow.config;

import static com.payflow.repository.DatabaseRepository.*;
import static com.payflow.security.TenantContext.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.payflow.exception.GlobalExceptionHandler;
import com.payflow.exception.PayflowException;
import com.payflow.security.Actor;
import com.payflow.security.RateLimit;
import com.payflow.service.AuthService;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.context.annotation.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
public class SecurityConfig {
  @Bean
  BCryptPasswordEncoder encoder() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  SecurityFilterChain chain(
      HttpSecurity http, AuthService auth, RateLimit limiter, ObjectMapper json) throws Exception {
    return http.csrf(c -> c.disable())
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(
            a ->
                a.requestMatchers(
                        "/api/v1/auth/login",
                        "/api/v1/auth/refresh",
                        "/actuator/health",
                        "/swagger-ui/**",
                        "/swagger-ui.html",
                        "/v3/api-docs/**",
                        "/error")
                    .permitAll()
                    .anyRequest()
                    .authenticated())
        .exceptionHandling(e -> e.authenticationEntryPoint((q, r, x) -> deny(r, json, error(7))))
        .addFilterBefore(
            new OncePerRequestFilter() {
              protected void doFilterInternal(
                  HttpServletRequest q, HttpServletResponse r, FilterChain chain)
                  throws IOException, ServletException {
                MDC.put("trace", UUID.randomUUID().toString());
                try {
                  if (q.getRequestURI().endsWith("/login")) limiter.apply(q.getRemoteAddr(), 30);
                  String header = q.getHeader("Authorization");
                  if (header != null) {
                    if (!header.startsWith("Bearer ")) throw error(7);
                    Actor a = auth.verify(header.substring(7));
                    limiter.apply(a.bank() + ":" + a.user(), 180);
                    set(a);
                    SecurityContextHolder.getContext()
                        .setAuthentication(
                            new UsernamePasswordAuthenticationToken(a, null, List.of()));
                  }
                  chain.doFilter(q, r);
                } catch (PayflowException e) {
                  deny(r, json, e);
                } finally {
                  clear();
                  MDC.remove("trace");
                }
              }
            },
            UsernamePasswordAuthenticationFilter.class)
        .build();
  }

  private void deny(HttpServletResponse r, ObjectMapper json, PayflowException e)
      throws IOException {
    r.setStatus(e.status);
    r.setContentType("application/json");
    json.writeValue(r.getOutputStream(), GlobalExceptionHandler.failure(e));
  }
}
