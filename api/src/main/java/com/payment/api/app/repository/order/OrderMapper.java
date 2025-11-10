package com.payment.api.app.repository.order;

import com.payment.api.app.entity.Order;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Optional;

/**
 * 주문 Mapper 인터페이스
 * MyBatis를 통한 Order 데이터 접근
 */
@Mapper
public interface OrderMapper {

    /**
     * 주문 생성
     *
     * @param order 주문 정보
     */
    void insertOrder(Order order);

    /**
     * 주문 ID로 주문 조회 (order_items 포함)
     *
     * @param orderId 주문 ID
     * @return 주문 정보 (Optional)
     */
    Optional<Order> selectById(Long orderId);

    /**
     * 회원 ID로 주문 목록 조회 (페이징)
     *
     * @param memberId 회원 ID
     * @param offset   페이징 오프셋 (0부터 시작)
     * @param limit    페이지당 조회 개수
     * @return 주문 목록
     */
    List<Order> selectByMemberId(Long memberId, int offset, int limit);

    /**
     * 회원의 주문 총 개수 조회
     *
     * @param memberId 회원 ID
     * @return 주문 개수
     */
    Long countByMemberId(Long memberId);

    /**
     * 주문 상태 업데이트
     *
     * @param orderId 주문 ID
     * @param status  변경할 상태
     */
    void updateStatus(Long orderId, String status);

    /**
     * 주문번호 조회 (동시성 처리용 - SELECT FOR UPDATE)
     *
     * @param orderId 주문 ID
     * @return 주문번호
     */
    Optional<String> selectOrderNumberForLocking(Long orderId);
}
