package com.payment.api.app.dto.request.payment;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 결제 준비 요청 DTO
 * - 주문서에서 "결제하기" 클릭 시 전송
 * - PG 결제 위젯 초기화에 필요한 정보
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentReadyRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "주문 ID (결제 준비 단계에서는 NULL 가능)", example = "null")
    @JsonProperty("orderId")
    private Long orderId;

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

    @Schema(description = "PG사 (INICIS, TOSS_PAY, 또는 NULL로 자동 선택)", example = "INICIS")
    @JsonProperty("pgCompany")
    private String pgCompany;

    @Schema(description = "상점 ID / 주문번호", example = "ORD-20251027-001")
    @JsonProperty("merchantId")
    private String merchantId;

    @Schema(description = "회원 이메일", example = "user@example.com")
    @JsonProperty("memberEmail")
    private String memberEmail;

    @Schema(description = "회원 휴대폰번호", example = "010-1234-5678")
    @JsonProperty("memberPhone")
    private String memberPhone;

    @Schema(description = "구매자명", example = "홍길동")
    @JsonProperty("buyerName")
    private String buyerName;

    @Schema(description = "상품명", example = "상품 3개")
    @JsonProperty("goodName")
    private String goodName;
}
