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
 * 결제 승인 응답 DTO
 * - 결제 완료 후 주문 정보 포함
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentApproveResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "결제 ID", example = "PAY-20251027-001")
    @JsonProperty("paymentId")
    private String paymentId;

    @Schema(description = "주문 ID", example = "1")
    @JsonProperty("orderId")
    private Long orderId;

    @Schema(description = "주문번호", example = "ORD-20251027-001")
    @JsonProperty("orderNumber")
    private String orderNumber;

    @Schema(description = "상품 총액", example = "150000")
    @JsonProperty("totalAmount")
    private Long totalAmount;

    @Schema(description = "사용 적립금", example = "50000")
    @JsonProperty("pointAmount")
    private Long pointAmount;

    @Schema(description = "최종 결제액", example = "100000")
    @JsonProperty("paymentAmount")
    private Long paymentAmount;

    @Schema(description = "결제 상태", example = "APPROVED")
    @JsonProperty("paymentStatus")
    private String paymentStatus;

    @Schema(description = "선택된 PG사", example = "INICIS")
    @JsonProperty("pgCompany")
    private String pgCompany;

    @Schema(description = "결제 방법 (CARD, POINT)", example = "CARD")
    @JsonProperty("paymentMethod")
    private String paymentMethod;

    @Schema(description = "PG사 결제 ID (거래번호)", example = "INICIS-PAY-12345678")
    @JsonProperty("pgPaymentId")
    private String pgPaymentId;

    @Schema(description = "결제 일시", example = "2025-10-27T10:05:00.000")
    @JsonProperty("paidAt")
    private LocalDateTime paidAt;

    @Schema(description = "생성 일시", example = "2025-10-27T10:00:00.000")
    @JsonProperty("createdAt")
    private LocalDateTime createdAt;
}
