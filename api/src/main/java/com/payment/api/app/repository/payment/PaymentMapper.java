package com.payment.api.app.repository.payment;

import com.payment.api.app.entity.Payment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

/**
 * 결제 Mapper
 * - 결제 데이터 CRUD
 */
@Mapper
public interface PaymentMapper {

    /**
     * 결제 데이터 저장
     * @param payment 결제 엔티티
     */
    void insertPayment(Payment payment);

    /**
     * 결제 ID로 조회
     * @param paymentId 결제 ID
     * @param paymentMethod 결제 방법
     * @return 결제 정보
     */
    Optional<Payment> selectById(@Param("paymentId") String paymentId, @Param("paymentMethod") String paymentMethod);

    /**
     * 주문 ID로 모든 결제 조회 (카드 + 포인트)
     * @param orderId 주문 ID
     * @return 결제 목록
     */
    List<Payment> selectByOrderId(@Param("orderId") Long orderId);

    /**
     * 회원 결제 목록 조회 (페이징)
     * @param memberId 회원 ID
     * @param offset 오프셋
     * @param limit 한 페이지 크기
     * @return 결제 목록
     */
    List<Payment> selectByMemberId(@Param("memberId") Long memberId, @Param("offset") int offset, @Param("limit") int limit);

    /**
     * 회원의 결제 건수 조회
     * @param memberId 회원 ID
     * @return 결제 건수
     */
    long countByMemberId(@Param("memberId") Long memberId);

    /**
     * 결제 상태 업데이트
     * @param paymentId 결제 ID
     * @param paymentMethod 결제 방법
     * @param status 변경할 상태
     */
    void updatePaymentStatus(@Param("paymentId") String paymentId, @Param("paymentMethod") String paymentMethod, @Param("status") String status);

    /**
     * PG 정보 업데이트 (승인 후)
     * @param paymentId 결제 ID
     * @param paymentMethod 결제 방법
     * @param pgPaymentId PG사 결제 ID
     * @param transactionId 거래 ID
     * @param confirmPrice 원거래 승인액 (부분환불 API 호출 시 필수)
     */
    void updatePaymentWithPgInfo(@Param("paymentId") String paymentId, @Param("paymentMethod") String paymentMethod,
                                  @Param("pgPaymentId") String pgPaymentId, @Param("transactionId") String transactionId,
                                  @Param("confirmPrice") Long confirmPrice);

    /**
     * 결제 ID로 첫 번째 결제 조회
     * @param paymentId 결제 ID
     * @return 결제 정보 (첫 번째 payment_method)
     */
    Optional<Payment> selectByPaymentId(@Param("paymentId") String paymentId);

    /**
     * 주문 ID로 특정 결제 방법 조회
     * @param orderId 주문 ID
     * @param paymentMethod 결제 방법
     * @return 결제 정보
     */
    Optional<Payment> selectByOrderIdAndMethod(@Param("orderId") Long orderId, @Param("paymentMethod") String paymentMethod);

    /**
     * 결제 레코드에 주문 ID 업데이트 (주문 생성 후)
     * @param paymentId 결제 ID
     * @param orderId 주문 ID
     */
    void updateOrderIdInPayment(@Param("paymentId") String paymentId, @Param("orderId") Long orderId);

    /**
     * 특정 결제 방법의 레코드에 주문 ID 업데이트
     * @param paymentId 결제 ID
     * @param paymentMethod 결제 방법 (CARD, POINT)
     * @param orderId 주문 ID
     */
    void updatePaymentOrderId(@Param("paymentId") String paymentId, @Param("paymentMethod") String paymentMethod, @Param("orderId") Long orderId);
}
