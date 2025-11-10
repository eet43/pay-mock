package com.payment.api.app.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.apache.ibatis.type.Alias;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 결제 엔티티
 * - 신용카드, 포인트 결제 정보 저장
 * - 혼합 결제 시 payment_id는 동일하고 payment_method로 구분
 */
@Alias("Payment")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Payment implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 결제 ID (PK, 포맷: PAY-YYYYMMDD-NNN) */
    private String paymentId;

    /** 결제 방법 (PK, CARD: 신용카드, POINT: 적립금) */
    private String paymentMethod;

    /** 주문 ID (FK, NULL 가능: 결제 준비 단계) */
    private Long orderId;

    /** 회원 ID (FK) */
    private Long memberId;

    /** PG사 (INICIS, TOSS_PAY) */
    private String pgCompany;

    /** 결제 금액 */
    private Long amount;

    /** 결제 상태 (PENDING, APPROVED, CANCELLED, FAILED) */
    private String paymentStatus;

    /** PG사 결제 ID (승인 후) */
    private String pgPaymentId;

    /** 상점 ID / 주문번호 */
    private String merchantId;

    /** 거래 ID (승인 후) */
    private String transactionId;

    /** 원거래 승인액 (INICIS 부분환불 API 호출 시 필수) */
    private Long confirmPrice;

    /** 영수증 URL */
    private String receiptUrl;

    /** 생성 일시 */
    private LocalDateTime createdAt;

    /** 수정 일시 */
    private LocalDateTime updatedAt;
}
