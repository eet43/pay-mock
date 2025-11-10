package com.payment.api.app.service.points;

import com.payment.api.app.dto.response.points.PointHistoryListResponse;
import com.payment.api.app.dto.response.points.PointsResponse;

/**
 * 적립금 서비스 인터페이스
 * 적립금 관리 관련 비즈니스 로직 정의
 */
public interface PointsService {

    /**
     * 적립금 초기화
     * 회원 가입 시 초기 적립금 지급
     *
     * @param memberId 회원 ID
     * @param initialAmount 초기 적립금 액수
     */
    void initializePoints(Long memberId, Long initialAmount);

    /**
     * 적립금 잔액 조회
     *
     * @param memberId 회원 ID
     * @return 적립금 정보
     */
    PointsResponse getBalance(Long memberId);

    /**
     * 사용 가능한 적립금 조회
     *
     * @param memberId 회원 ID
     * @return 사용 가능한 적립금 액수
     */
    Long getAvailableAmount(Long memberId);

    /**
     * 적립금 차감 (결제 승인 시)
     *
     * @param memberId 회원 ID
     * @param amount 차감할 금액
     * @param description 설명
     * @throws IllegalArgumentException 잔액 부족 또는 유효하지 않은 금액
     */
    void deductPoints(Long memberId, Long amount, String description);

    /**
     * 적립금 환불 (주문 취소 시)
     *
     * @param memberId 회원 ID
     * @param amount 환불할 금액
     * @param description 설명
     * @throws IllegalArgumentException 유효하지 않은 금액
     */
    void refundPoints(Long memberId, Long amount, String description);

    /**
     * 적립금 이력 조회
     *
     * @param memberId 회원 ID
     * @param page 페이지 번호 (0-based)
     * @param size 페이지당 항목 수
     * @param type 이력 유형 (ALL, EARN, USE, REFUND)
     * @return 적립금 이력 목록
     */
    PointHistoryListResponse getHistory(Long memberId, int page, int size, String type);
}
