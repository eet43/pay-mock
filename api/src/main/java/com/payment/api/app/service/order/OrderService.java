package com.payment.api.app.service.order;

import com.payment.api.app.dto.request.order.CancelOrderItemRequest;
import com.payment.api.app.dto.request.order.CreateOrderSheetRequest;
import com.payment.api.app.dto.response.order.OrderListResponse;
import com.payment.api.app.dto.response.order.OrderResponse;
import com.payment.api.app.dto.response.order.OrderSheetResponse;

import java.util.List;

/**
 * 주문 Service 인터페이스
 */
public interface OrderService {

    /**
     * 주문서 생성 (조회만, DB 저장 X)
     *
     * @param memberId 회원 ID
     * @param request  주문서 요청 (cartItemIds 또는 productId+quantity)
     * @return 주문서 정보
     */
    OrderSheetResponse createOrderSheet(Long memberId, CreateOrderSheetRequest request);

    /**
     * 주문 생성 (결제 승인 후)
     * - 결제 승인 API 내에서만 호출
     * - Order, OrderItems 저장
     * - PointsService.deductPoints() 호출
     *
     * @param memberId    회원 ID
     * @param orderSheet  주문서 데이터
     * @param pointAmount 사용한 적립금
     * @return 생성된 주문 정보
     */
    OrderResponse createOrderWithItems(Long memberId, OrderSheetResponse orderSheet, Long pointAmount);

    /**
     * 주문 상세 조회
     *
     * @param orderId 주문 ID
     * @return 주문 상세 정보
     */
    OrderResponse getOrder(Long orderId);

    /**
     * 회원의 주문 목록 조회 (페이징)
     *
     * @param memberId 회원 ID
     * @param page     페이지 번호 (0-based)
     * @param size     페이지당 아이템 수
     * @return 주문 목록
     */
    List<OrderResponse> getOrdersByMember(Long memberId, int page, int size);

    /**
     * 회원의 주문 목록 조회 (페이징 정보 포함)
     * Frontend 요청용 - 페이지 정보가 포함된 응답
     *
     * @param memberId 회원 ID
     * @param page     페이지 번호 (0-based)
     * @param size     페이지당 아이템 수
     * @return 페이징 정보가 포함된 주문 목록
     */
    OrderListResponse getOrdersByMemberWithPaging(Long memberId, int page, int size);

    /**
     * 주문 전체취소
     * - 모든 상품 취소
     * - INICIS 전체취소 API 호출
     * - 모든 카드 + 포인트 결제액 환불
     *
     * @param orderId 주문 ID
     */
    void cancelOrderAll(Long orderId);

    /**
     * 주문 부분취소 (상품별)
     *
     * @param orderId 주문 ID
     * @param request 취소 요청
     */
    void cancelOrderItems(Long orderId, CancelOrderItemRequest request);
}
