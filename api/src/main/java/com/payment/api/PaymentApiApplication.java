package com.payment.api;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Configuration;

/**
 * Payment API Application
 * Spring Boot 애플리케이션 진입점
 */
@SpringBootApplication
@Configuration
@MapperScan("com.payment.api.app.repository")
public class PaymentApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(PaymentApiApplication.class, args);
    }
}
