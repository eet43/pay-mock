package com.payment.api.app.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.apache.ibatis.type.Alias;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 결제 환불 이력 엔티티
 * - 주문 취소 시 환불 기록
 * - 카드/포인트 부분 환불 추적
 */
@Alias("PaymentRefundHistory")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentRefundHistory implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 환불 ID (PK) */
    private Long refundId;

    /** 결제 ID (FK) */
    private String paymentId;

    /** 결제 방법 (CARD, POINT) */
    private String paymentMethod;

    /** 주문 ID (FK) */
    private Long orderId;

    /** 환불 금액 */
    private Long refundAmount;

    /** 환불 상태 (PENDING, APPROVED, FAILED) */
    private String refundStatus;

    /** 환불 사유 */
    private String refundReason;

    /** PG사 환불 ID */
    private String pgRefundId;

    /** 생성 일시 */
    private LocalDateTime createdAt;

    /** 수정 일시 */
    private LocalDateTime updatedAt;
}
