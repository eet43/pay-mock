package com.payment.api.app.service.payment;

import com.payment.api.app.dto.request.payment.PaymentApproveRequest;
import com.payment.api.app.dto.request.payment.PaymentReadyRequest;
import com.payment.api.app.dto.response.payment.PaymentApproveResponse;
import com.payment.api.app.dto.response.payment.PaymentListResponse;
import com.payment.api.app.dto.response.payment.PaymentReadyResponse;
import com.payment.api.app.entity.Payment;

/**
 * 결제 서비스 인터페이스
 * - 결제 준비 (결제 위젯 초기화)
 * - 결제 승인 (주문 생성 + 포인트 차감 + 재고 차감)
 * - 결제 환불 (카드 먼저, 포인트 나중)
 * - 결제 내역 조회
 */
public interface PaymentService {

    /**
     * 결제 준비 (결제 위젯 초기화)
     * - 결제 ID 생성
     * - PG사 자동 선택
     * - 결제 위젯 설정 정보 반환
     *
     * @param memberId 회원 ID
     * @param request 결제 준비 요청
     * @return 결제 위젯 설정 정보
     */
    PaymentReadyResponse readyPayment(Long memberId, PaymentReadyRequest request);

    /**
     * 결제 승인 (최종 결제 처리)
     * - 포인트 차감
     * - 주문 생성
     * - 재고 차감
     * - 결제 데이터 저장
     *
     * @param memberId 회원 ID
     * @param request 결제 승인 요청
     * @return 승인 결과 (orderId 포함)
     */
    PaymentApproveResponse approvePayment(Long memberId, PaymentApproveRequest request);

    /**
     * 결제 전체취소
     * - 모든 카드 결제액 환불 (INICIS 전체취소 API)
     * - 모든 포인트 결제액 환불
     *
     * @param orderId 주문 ID
     */
    void totalRefundPayment(Long orderId);

    /**
     * 결제 환불 (부분취소)
     * - 카드 금액 먼저 환불
     * - 포인트 금액 나중에 환불 (차감액만)
     *
     * @param orderId 주문 ID
     * @param refundAmount 환불 금액
     */
    void refundPayment(Long orderId, Long refundAmount);

    /**
     * 회원의 결제 내역 조회 (페이징)
     *
     * @param memberId 회원 ID
     * @param page 페이지 번호 (0-based)
     * @param size 페이지당 항목 수
     * @return 결제 내역 목록
     */
    PaymentListResponse getPaymentsByMember(Long memberId, int page, int size);

    /**
     * 결제 ID로 결제 조회
     *
     * @param paymentId 결제 ID
     * @param paymentMethod 결제 방법
     * @return 결제 정보
     */
    Payment getPaymentById(String paymentId, String paymentMethod);

    /**
     * 주문 ID로 모든 결제 조회
     *
     * @param orderId 주문 ID
     * @return 결제 목록
     */
    java.util.List<Payment> getPaymentsByOrderId(Long orderId);

    /**
     * 결제 데이터 저장 (내부용)
     *
     * @param payment 결제 엔티티
     */
    void savePayment(Payment payment);
}
