package com.payment.api.app.config;

import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;

/**
 * REST Client 설정
 * 외부 API 호출을 위한 RestTemplate 빈 설정
 */
@Configuration
public class RestClientConfig {

    /**
     * RestTemplate 빈 생성
     * - 타임아웃: 10초
     * - 연결 타임아웃: 5초
     * - 버퍼링: 요청/응답 로깅용
     */
    @Bean
    public RestTemplate restTemplate(RestTemplateBuilder builder) {
        return builder
                .setConnectTimeout(Duration.ofSeconds(5))
                .setReadTimeout(Duration.ofSeconds(10))
                .requestFactory(this::clientHttpRequestFactory)
                .build();
    }

    /**
     * ClientHttpRequestFactory 생성
     * 버퍼링을 활성화하여 요청/응답 본문을 로깅할 수 있도록 함
     */
    private ClientHttpRequestFactory clientHttpRequestFactory() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);  // 5초
        factory.setReadTimeout(10000);    // 10초
        factory.setBufferRequestBody(true);

        return new BufferingClientHttpRequestFactory(factory);
    }
}
