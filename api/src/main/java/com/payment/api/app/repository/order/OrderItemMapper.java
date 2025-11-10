package com.payment.api.app.repository.order;

import com.payment.api.app.entity.OrderItem;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Optional;

/**
 * 주문 상품 Mapper 인터페이스
 * MyBatis를 통한 OrderItem 데이터 접근
 */
@Mapper
public interface OrderItemMapper {

    /**
     * 주문 상품 생성
     *
     * @param orderItem 주문 상품 정보
     */
    void insertOrderItem(OrderItem orderItem);

    /**
     * 주문 ID로 주문 상품 목록 조회
     *
     * @param orderId 주문 ID
     * @return 주문 상품 목록
     */
    List<OrderItem> selectByOrderId(Long orderId);

    /**
     * 주문 상품 ID로 조회
     *
     * @param orderItemId 주문 상품 ID
     * @return 주문 상품 정보 (Optional)
     */
    Optional<OrderItem> selectById(Long orderItemId);

    /**
     * 주문 상품 상태 업데이트
     *
     * @param orderItemId 주문 상품 ID
     * @param status      변경할 상태
     */
    void updateItemStatus(Long orderItemId, String status);
}
