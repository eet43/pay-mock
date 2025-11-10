package com.payment.api.app.dto.response.payment;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * PG 결제 위젯 설정 DTO
 * - Frontend에서 결제 모듈 초기화에 필요한 정보
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentPgConfigDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "상점 ID (MID)", example = "INIpayTest")
    @JsonProperty("merchantId")
    private String merchantId;

    @Schema(description = "클라이언트 키", example = "test_client_key_12345")
    @JsonProperty("clientKey")
    private String clientKey;

    @Schema(description = "상품명", example = "상품 3개")
    @JsonProperty("orderName")
    private String orderName;

    @Schema(description = "성공 URL", example = "https://example.com/api/payments/callback/success")
    @JsonProperty("successUrl")
    private String successUrl;

    @Schema(description = "실패 URL", example = "https://example.com/api/payments/callback/fail")
    @JsonProperty("failUrl")
    private String failUrl;

    @Schema(description = "취소 URL", example = "https://example.com/api/payments/callback/cancel")
    @JsonProperty("cancelUrl")
    private String cancelUrl;

    @Schema(description = "PG 결제 모듈 URL", example = "https://stdpay.inicis.com/stdjs/INIStdPay.js")
    @JsonProperty("paymentModuleUrl")
    private String paymentModuleUrl;
}
