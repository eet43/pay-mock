package com.payment.api.app.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.apache.ibatis.type.Alias;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * PG사 설정 엔티티
 * - 이니시스, 토스페이 등 PG사 설정 정보
 * - 가중치 기반 자동 선택에 사용
 */
@Alias("PaymentPgConfig")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentPgConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 설정 ID (PK) */
    private Long configId;

    /** PG사 이름 (INICIS, TOSS_PAY) */
    private String pgCompany;

    /** 가중치 (확률 선택용) */
    private Integer weight;

    /** 활성화 여부 */
    private Boolean enabled;

    /** 클라이언트 키 (Frontend용) */
    private String clientKey;

    /** 서버 키 (Backend용) */
    private String secretKey;

    /** 서명 키 (SHA256 생성용) */
    private String signKey;

    /** API 키 */
    private String apiKey;

    /** 해시 키 */
    private String hashKey;

    /** API 엔드포인트 */
    private String apiEndpoint;

    /** 생성 일시 */
    private LocalDateTime createdAt;

    /** 수정 일시 */
    private LocalDateTime updatedAt;
}
