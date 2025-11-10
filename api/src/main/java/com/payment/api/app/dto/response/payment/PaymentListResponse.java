package com.payment.api.app.dto.response.payment;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 결제 목록 응답 DTO (페이징)
 * - 마이페이지 결제 내역 조회
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentListResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "결제 목록")
    @JsonProperty("payments")
    private List<PaymentInfo> payments;

    @Schema(description = "전체 결제 건수", example = "10")
    @JsonProperty("totalCount")
    private Long totalCount;

    @Schema(description = "현재 페이지 (0-based)", example = "0")
    @JsonProperty("page")
    private Integer page;

    @Schema(description = "페이지당 항목 수", example = "20")
    @JsonProperty("size")
    private Integer size;

    @Schema(description = "전체 페이지 수", example = "1")
    @JsonProperty("totalPages")
    private Integer totalPages;

    /**
     * 결제 정보
     */
    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PaymentInfo implements Serializable {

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

        @Schema(description = "PG사", example = "INICIS")
        @JsonProperty("pgCompany")
        private String pgCompany;

        @Schema(description = "결제 방법 (CARD, POINT)", example = "CARD")
        @JsonProperty("paymentMethod")
        private String paymentMethod;

        @Schema(description = "결제 일시", example = "2025-10-27T10:05:00.000")
        @JsonProperty("paidAt")
        private LocalDateTime paidAt;

        @Schema(description = "생성 일시", example = "2025-10-27T10:00:00.000")
        @JsonProperty("createdAt")
        private LocalDateTime createdAt;
    }
}
