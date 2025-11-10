package com.payment.api.app.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.session.data.redis.config.annotation.web.http.EnableRedisHttpSession;
import org.springframework.web.cors.CorsConfigurationSource;

/**
 * Security Configuration (Spring Security 6.3+ + Redis Session)
 * 보안 관련 설정을 담당합니다.
 *
 * 쿠키 설정:
 * - HttpOnly: JavaScript 접근 불가 (application.yml: http-only: true)
 * - Secure: HTTPS 전송만 (application.yml: secure: false, 프로덕션에서 true로 변경)
 * - SameSite: CSRF 방지 (application.yml: same-site: lax)
 * - Path: /api (application.yml: path: /api)
 * - Domain: 요청 도메인 자동 적용
 * - MaxAge: 30분 (maxInactiveIntervalInSeconds = 1800)
 */
@Configuration
@EnableWebSecurity
@EnableRedisHttpSession(maxInactiveIntervalInSeconds = 1800) // 30분
public class SecurityConfig {

    /**
     * BCrypt 패스워드 인코더 Bean
     * 비밀번호 암호화에 사용합니다.
     */
    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Spring Security Filter Chain 설정
     * Redis를 사용한 세션 관리
     *
     * 주의: Spring Security의 인증 체크를 비활성화하고,
     * 세션 기반 인증만 사용합니다.
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, CorsConfigurationSource corsConfigurationSource) throws Exception {
        http
            // CORS 설정
            .cors(cors -> cors.configurationSource(corsConfigurationSource))
            // CSRF 보호 비활성화 (REST API용)
            .csrf(csrf -> csrf.disable())
            // 인증 설정
            .authorizeHttpRequests(authz -> authz
                // 인증 없이 허용할 경로
                .requestMatchers("/auth/**").permitAll()
                .requestMatchers("/swagger-ui/**").permitAll()
                .requestMatchers("/v3/api-docs/**").permitAll()
                // 모든 요청 허용 (세션 기반 인증은 Controller에서 수행)
                .anyRequest().permitAll()
            )
            // Basic Authentication 비활성화
            .httpBasic(httpBasic -> httpBasic.disable())
            // Form Login 비활성화
            .formLogin(formLogin -> formLogin.disable());

        return http.build();
    }
}
