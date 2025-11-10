package com.payment.api.app.repository.payment;

import com.payment.api.app.entity.PaymentRefundHistory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 환불 이력 Mapper
 */
@Mapper
public interface PaymentRefundHistoryMapper {

    /**
     * 환불 이력 저장
     * @param history 환불 이력 엔티티
     */
    void insertRefundHistory(PaymentRefundHistory history);

    /**
     * 결제 ID로 환불 이력 조회
     * @param paymentId 결제 ID
     * @return 환불 이력 목록
     */
    List<PaymentRefundHistory> selectByPaymentId(@Param("paymentId") String paymentId);

    /**
     * 주문 ID로 환불 이력 조회
     * @param orderId 주문 ID
     * @return 환불 이력 목록
     */
    List<PaymentRefundHistory> selectByOrderId(@Param("orderId") Long orderId);

    /**
     * 환불 상태 업데이트
     * @param refundId 환불 ID
     * @param status 변경할 상태
     */
    void updateRefundStatus(@Param("refundId") Long refundId, @Param("status") String status);

    /**
     * PG 환불 ID 업데이트
     * @param refundId 환불 ID
     * @param pgRefundId PG사 환불 ID
     */
    void updatePgRefundId(@Param("refundId") Long refundId, @Param("pgRefundId") String pgRefundId);

    /**
     * 주문별 결제 방식별 누적 환불액 조회
     * - 부분취소 시 이미 환불된 금액 계산용
     * @param orderId 주문 ID
     * @param paymentMethod 결제 방식 (CARD, POINT)
     * @return 누적 환불액
     */
    long selectTotalRefundByOrderAndMethod(@Param("orderId") Long orderId, @Param("paymentMethod") String paymentMethod);
}
