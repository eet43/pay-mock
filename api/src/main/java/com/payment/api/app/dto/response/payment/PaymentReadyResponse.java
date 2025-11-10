package com.payment.api.app.dto.response.payment;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 결제 준비 응답 DTO
 * - PG 결제 위젯 초기화에 필요한 모든 정보 포함
 * - 이니시스 공식 SDK(INIStdPay.js) 호출에 필요한 파라미터 포함
 */
@Getter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class PaymentReadyResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "결제 ID", example = "PAY-20251027-001")
    @JsonProperty("paymentId")
    private String paymentId;

    @Schema(description = "상품 총액", example = "150000")
    @JsonProperty("totalAmount")
    private Long totalAmount;

    @Schema(description = "사용 적립금", example = "50000")
    @JsonProperty("pointAmount")
    private Long pointAmount;

    @Schema(description = "최종 결제액", example = "100000")
    @JsonProperty("paymentAmount")
    private Long paymentAmount;

    @Schema(description = "결제 방법 (CARD, POINT)", example = "CARD")
    @JsonProperty("paymentMethod")
    private String paymentMethod;

    @Schema(description = "선택된 PG사 (INICIS, TOSS_PAY)", example = "INICIS")
    @JsonProperty("pgCompany")
    private String pgCompany;

    @Schema(description = "PG 결제 위젯 설정")
    @JsonProperty("pgConfig")
    private PaymentPgConfigDTO pgConfig;

    // ===== 이니시스 공식 SDK 필수 파라미터 =====

    @Schema(description = "이니시스 상점 ID (MID)", example = "INIpayTest")
    @JsonProperty("mid")
    private String mid;

    @Schema(description = "이니시스 signature (SHA256)", example = "base64_encoded_hash")
    @JsonProperty("signature")
    private String signature;

    @Schema(description = "이니시스 verification (SHA256)", example = "base64_encoded_hash")
    @JsonProperty("verification")
    private String verification;

    @Schema(description = "이니시스 mKey (SHA256)", example = "base64_encoded_hash")
    @JsonProperty("mKey")
    private String mKey;

    @Schema(description = "이니시스 타임스탬프 (TimeInMillis)", example = "1698376800000")
    @JsonProperty("timestamp")
    private Long timestamp;

    // ===== TOSS_PAY 공식 SDK 필수 파라미터 =====

    @Schema(description = "토스페이 Client Key (공개키)", example = "test_ck_DpexMgkW36PL5OnYYn7drGbR5ozO")
    @JsonProperty("clientKey")
    private String clientKey;

    @Schema(description = "생성 일시", example = "2025-10-27T10:00:00.000")
    @JsonProperty("createdAt")
    private LocalDateTime createdAt;
}
