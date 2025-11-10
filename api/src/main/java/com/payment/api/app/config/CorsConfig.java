package com.payment.api.app.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * CORS Configuration
 * Cross-Origin Resource Sharing 정책을 설정합니다.
 *
 * 쿠키 처리 방식:
 * 1. Frontend에서 fetch API 호출 시 credentials: 'include' 설정
 * 2. Backend CORS에서 allowCredentials(true) 설정
 * 3. Spring Session이 JSESSIONID 쿠키 생성 (Redis 저장)
 * 4. Frontend 브라우저가 쿠키 자동 저장
 * 5. 다음 요청에서 credentials: 'include'로 쿠키 자동 전송
 *
 * 새로고침 시:
 * - 브라우저의 저장된 쿠키가 자동으로 요청에 포함
 * - Backend에서 세션 검증
 * - Frontend AuthProvider에서 getMember() 호출로 회원정보 복구
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    /**
     * WebMvcConfigurer를 통한 CORS 설정
     * Spring MVC의 모든 엔드포인트에 CORS를 적용합니다.
     */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins(
                        "http://localhost:3000",
                        "http://localhost:3001",
                        "http://127.0.0.1:3000"
                )
                .allowedMethods("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }

    /**
     * CorsConfigurationSource Bean
     * Spring Security에서 사용할 CORS 설정입니다.
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();

        // 허용할 origin 설정
        configuration.addAllowedOrigin("http://localhost:3000");
        configuration.addAllowedOrigin("http://localhost:3001");
        configuration.addAllowedOrigin("http://127.0.0.1:3000");
        configuration.addAllowedOrigin("null");  // Inicis 새 창에서 null origin 허용

        // 허용할 HTTP 메서드
        configuration.addAllowedMethod("GET");
        configuration.addAllowedMethod("POST");
        configuration.addAllowedMethod("PUT");
        configuration.addAllowedMethod("DELETE");
        configuration.addAllowedMethod("PATCH");
        configuration.addAllowedMethod("OPTIONS");

        // 허용할 헤더
        configuration.addAllowedHeader("*");

        // 클라이언트가 응답에서 읽을 수 있는 헤더
        configuration.addExposedHeader("*");

        // 인증 정보 포함 여부 (세션, 쿠키 등)
        configuration.setAllowCredentials(true);

        // preflight 요청 캐시 시간 (초 단위)
        configuration.setMaxAge(3600L);

        // CORS 설정을 모든 경로에 적용
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);

        return source;
    }
}
