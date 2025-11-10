package com.payment.api.app.dto.request.payment;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.payment.api.app.dto.response.order.OrderSheetResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 결제 승인 요청 DTO
 * - PG사에서 받은 인증 토큰과 정보로 최종 승인 요청
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentApproveRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "결제 ID", example = "PAY-20251027-001")
    @JsonProperty("paymentId")
    private String paymentId;

    @Schema(description = "PG사 결제 ID (이니시스: tid)", example = "INICIS-PAY-12345678")
    @JsonProperty("pgPaymentId")
    private String pgPaymentId;

    @Schema(description = "PG사 (INICIS, TOSS_PAY)", example = "INICIS")
    @JsonProperty("pgCompany")
    private String pgCompany;

    @Schema(description = "결제 방법 (CARD, POINT)", example = "CARD")
    @JsonProperty("paymentMethod")
    private String paymentMethod;

    @Schema(description = "결제 상태 (APPROVED, FAILED)", example = "APPROVED")
    @JsonProperty("paymentStatus")
    private String paymentStatus;

    @Schema(description = "상품 총액", example = "150000")
    @JsonProperty("totalAmount")
    private Long totalAmount;

    @Schema(description = "사용 적립금", example = "50000")
    @JsonProperty("pointAmount")
    private Long pointAmount;

    @Schema(description = "최종 결제액", example = "100000")
    @JsonProperty("paymentAmount")
    private Long paymentAmount;

    @Schema(description = "결제 일시", example = "2025-10-27T10:05:00")
    @JsonProperty("paidAt")
    private LocalDateTime paidAt;

    @Schema(description = "거래 ID (이니시스: tid)", example = "20251027101234567890")
    @JsonProperty("transactionId")
    private String transactionId;

    @Schema(description = "주문번호", example = "ORD-20251027-001")
    @JsonProperty("merchantId")
    private String merchantId;

    @Schema(description = "이니시스 인증 토큰", example = "authToken12345...")
    @JsonProperty("authToken")
    private String authToken;

    @Schema(description = "이니시스 승인요청 URL (인증 결과에서 수신)", example = "https://stdapi.inicis.com/v1/payments/approval")
    @JsonProperty("authUrl")
    private String authUrl;

    @Schema(description = "주문서 데이터 (결제 승인 시 사용)", required = false)
    @JsonProperty("orderSheet")
    private OrderSheetResponse orderSheet;
}
