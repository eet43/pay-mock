package com.payment.api.app.service.order;

import com.payment.api.app.dto.request.order.CancelOrderItemRequest;
import com.payment.api.app.dto.request.order.CreateOrderSheetRequest;
import com.payment.api.app.dto.response.cart.CartItemResponse;
import com.payment.api.app.dto.response.order.MemberInfoResponse;
import com.payment.api.app.dto.response.order.OrderItemResponse;
import com.payment.api.app.dto.response.order.OrderListResponse;
import com.payment.api.app.dto.response.order.OrderResponse;
import com.payment.api.app.dto.response.order.OrderSheetResponse;
import com.payment.api.app.dto.response.order.ShippingInfoResponse;
import com.payment.api.app.entity.Order;
import com.payment.api.app.entity.OrderItem;
import com.payment.api.app.entity.Points;
import com.payment.api.app.repository.cart.CartItemMapper;
import com.payment.api.app.repository.member.MemberMapper;
import com.payment.api.app.repository.order.OrderItemMapper;
import com.payment.api.app.repository.order.OrderMapper;
import com.payment.api.app.repository.payment.PaymentRefundHistoryMapper;
import com.payment.api.app.repository.points.PointsMapper;
import com.payment.api.app.repository.points.PointsTrxMapper;
import com.payment.api.app.repository.product.ProductMapper;
import com.payment.api.app.service.payment.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * 주문 Service 구현 클래스
 */
@Service
@Slf4j
@RequiredArgsConstructor
@Transactional
public class OrderServiceImpl implements OrderService {

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final CartItemMapper cartItemMapper;
    private final MemberMapper memberMapper;
    private final ProductMapper productMapper;
    private final PointsMapper pointsMapper;
    private final PointsTrxMapper pointsTrxMapper;
    private final PaymentRefundHistoryMapper refundHistoryMapper;
    private final PaymentService paymentService;

    /**
     * 주문서 생성 (조회만, DB 저장 X)
     */
    @Override
    @Transactional(readOnly = true)
    public OrderSheetResponse createOrderSheet(Long memberId, CreateOrderSheetRequest request) {
        log.debug("Creating order sheet for memberId: {}", memberId);

        // 회원 정보 조회
        var member = memberMapper.selectById(memberId)
                .orElseThrow(() -> new IllegalArgumentException("회원을 찾을 수 없습니다."));

        // 주문 상품 목록 조회
        List<OrderItemResponse> items = new ArrayList<>();
        Long totalAmount = 0L;

        if (request.getCartItemIds() != null && !request.getCartItemIds().isEmpty()) {
            // 장바구니 선택 주문
            items = getOrderItemsFromCart(request.getCartItemIds());
        } else if (request.getProductId() != null && request.getQuantity() != null) {
            // 상품상세 바로주문
            items = getOrderItemFromProduct(request.getProductId(), request.getQuantity());
        } else {
            throw new IllegalArgumentException("유효하지 않은 주문서 데이터입니다.");
        }

        // 상품 총액 계산
        totalAmount = items.stream()
                .mapToLong(OrderItemResponse::getTotalPrice)
                .sum();

        // 사용 가능 적립금 조회
        var points = pointsMapper.selectByMemberId(memberId)
                .orElse(null);
        Long availablePoints = points != null ? points.getBalance() : 0L;

        // 주문서 응답 생성
        return OrderSheetResponse.builder()
                .cartId(null)
                .items(items)
                .totalAmount(totalAmount)
                .availablePoints(availablePoints)
                .memberInfo(MemberInfoResponse.builder()
                        .memberId(member.getMemberId())
                        .name(member.getName())
                        .phone(member.getPhone())
                        .address(member.getAddress())
                        .build())
                .build();
    }

    /**
     * 주문 생성 (결제 승인 후)
     *
     * 주의: 현재 이 메서드는 사용되지 않습니다.
     * PaymentService.approvePayment() 내에서 PaymentServiceImpl.createOrderWithItems() (private)를 직접 호출합니다.
     * 순환참조를 제거하기 위해 Order 생성 로직을 PaymentService로 이동했습니다.
     *
     * 하지만 이 메서드는 OrderService의 공개 인터페이스로 유지되어 향후 다른 용도에 사용될 수 있습니다.
     */
    @Override
    public OrderResponse createOrderWithItems(Long memberId, OrderSheetResponse orderSheet, Long pointAmount) {
        log.debug("Creating order for memberId: {}", memberId);

        // 재고 재확인
        for (OrderItemResponse item : orderSheet.getItems()) {
            var product = productMapper.selectById(item.getProductId())
                    .orElseThrow(() -> new IllegalArgumentException("상품을 찾을 수 없습니다."));
            if (product.getStock() < item.getQuantity()) {
                throw new IllegalArgumentException("재고가 부족합니다.");
            }
        }

        // 최소 결제액 검증
        Long paymentAmount = orderSheet.getTotalAmount() - pointAmount;
        if (paymentAmount < 100) {
            throw new IllegalArgumentException("최소 결제액(100원)을 넘지 못합니다.");
        }

        // 주문번호 생성 (ORD-YYYYMMDD-NNN 형식)
        String orderNumber = generateOrderNumber();

        // Order 엔티티 생성 및 저장
        Order order = Order.builder()
                .orderNumber(orderNumber)
                .memberId(memberId)
                .totalAmount(orderSheet.getTotalAmount())
                .pointAmount(pointAmount)
                .paymentAmount(paymentAmount)
                .orderStatus("COMPLETED")
                .shippingName(orderSheet.getMemberInfo().getName())
                .shippingPhone(orderSheet.getMemberInfo().getPhone())
                .shippingAddress(orderSheet.getMemberInfo().getAddress())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        orderMapper.insertOrder(order);
        log.debug("Order inserted with orderId: {}", order.getOrderId());

        // OrderItem들 저장
        List<OrderItem> orderItems = new ArrayList<>();
        for (OrderItemResponse item : orderSheet.getItems()) {
            OrderItem orderItem = OrderItem.builder()
                    .orderId(order.getOrderId())
                    .productId(item.getProductId())
                    .productName(item.getProductName())
                    .price(item.getPrice())
                    .quantity(item.getQuantity())
                    .itemStatus("COMPLETED")
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build();
            orderItemMapper.insertOrderItem(orderItem);
            orderItems.add(orderItem);
        }

        // 응답 생성 및 반환
        return buildOrderResponse(order, orderItems);
    }

    /**
     * 주문 상세 조회
     */
    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrder(Long orderId) {
        log.debug("Getting order with orderId: {}", orderId);

        var order = orderMapper.selectById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("주문을 찾을 수 없습니다."));

        // OrderItems 조회
        List<OrderItem> orderItems = orderItemMapper.selectByOrderId(orderId);

        return buildOrderResponse(order, orderItems);
    }

    /**
     * 회원의 주문 목록 조회 (페이징)
     */
    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> getOrdersByMember(Long memberId, int page, int size) {
        log.debug("Getting orders for memberId: {}, page: {}, size: {}", memberId, page, size);

        if (page < 0) {
            throw new IllegalArgumentException("유효하지 않은 페이지 번호입니다.");
        }

        int offset = page * size;
        List<Order> orders = orderMapper.selectByMemberId(memberId, offset, size);

        return orders.stream()
                .map(order -> {
                    List<OrderItem> orderItems = orderItemMapper.selectByOrderId(order.getOrderId());
                    return buildOrderResponse(order, orderItems);
                })
                .collect(Collectors.toList());
    }

    /**
     * 회원의 주문 목록 조회 (페이징 정보 포함)
     * Frontend 요청용 - 페이지 정보가 포함된 응답
     */
    @Override
    @Transactional(readOnly = true)
    public OrderListResponse getOrdersByMemberWithPaging(Long memberId, int page, int size) {
        log.debug("Getting orders with paging for memberId: {}, page: {}, size: {}", memberId, page, size);

        if (page < 0) {
            throw new IllegalArgumentException("유효하지 않은 페이지 번호입니다.");
        }

        // 주문 목록 조회
        List<OrderResponse> orders = getOrdersByMember(memberId, page, size);

        // 총 주문 개수 조회
        Long totalCount = orderMapper.countByMemberId(memberId);

        // 총 페이지 수 계산
        int totalPages = (int) Math.ceil((double) totalCount / size);

        // OrderListResponse 구성
        return OrderListResponse.builder()
                .orders(orders)
                .totalCount(totalCount)
                .page(page)
                .size(size)
                .totalPages(totalPages)
                .build();
    }

    /**
     * 주문 전체취소
     *
     * 처리 순서:
     * 1. 모든 OrderItem의 상태 확인 (COMPLETED만 취소 가능)
     * 2. 모든 OrderItem의 상태 업데이트 (CANCELLED)
     * 3. 전체 취소 금액 계산 (주문의 total_amount)
     * 4. PaymentService.totalRefundPayment() 호출
     *    - INICIS 전체취소 API
     *    - 모든 카드 결제액 환불
     *    - 모든 포인트 결제액 환불
     */
    @Override
    public void cancelOrderAll(Long orderId) {
        log.debug("Cancelling entire order for orderId: {}", orderId);

        // 주문 존재 확인
        var order = orderMapper.selectById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("주문을 찾을 수 없습니다."));

        // 모든 OrderItem 조회
        List<OrderItem> orderItems = orderItemMapper.selectByOrderId(orderId);
        if (orderItems.isEmpty()) {
            throw new IllegalArgumentException("취소할 상품이 없습니다.");
        }

        // 취소 가능한 상품 확인 (COMPLETED 상품만 취소, CANCELLED는 제외)
        // ✅ 부분 취소된 상품이 있어도 나머지 상품의 전체취소는 가능
        List<OrderItem> itemsToCancel = new ArrayList<>();
        for (OrderItem item : orderItems) {
            // CANCELLED 상품은 취소 대상에서 제외 (이미 취소됨)
            if (!"CANCELLED".equals(item.getItemStatus())) {
                itemsToCancel.add(item);
            }
        }

        // 취소할 상품이 없으면 에러
        if (itemsToCancel.isEmpty()) {
            throw new IllegalArgumentException("이미 취소된 상품이 포함되어 있습니다.");
        }

        // 모든 상품 상태 업데이트 (CANCELLED)
        for (OrderItem item : itemsToCancel) {
            orderItemMapper.updateItemStatus(item.getOrderItemId(), "CANCELLED");
            log.debug("Order item {} status updated to CANCELLED", item.getOrderItemId());
        }

        // PaymentService를 통한 전체취소 처리
        try {
            paymentService.totalRefundPayment(orderId);
            log.info("Total refund completed for order {}", orderId);
        } catch (Exception e) {
            log.error("Total refund failed for order {}: {}", orderId, e.getMessage(), e);
            throw new IllegalArgumentException("환불 처리 중 오류가 발생했습니다: " + e.getMessage());
        }

        log.info("Order {} completely cancelled. All {} items cancelled", orderId, itemsToCancel.size());
    }

    /**
     * 주문 부분취소 (상품별)
     *
     * 처리 순서 (PRD 기준):
     * 1. 취소할 상품들의 상태 확인 (COMPLETED만 취소 가능)
     * 2. 취소할 상품의 총액 계산
     * 3. 상품 상태 업데이트 (CANCELLED)
     * 4. PaymentService.refundPayment() 호출
     *    - PG사 부분취소 API (배경 작업)
     *    - 카드 환불 우선
     *    - 포인트 환불 (남은 금액만)
     */
    @Override
    public void cancelOrderItems(Long orderId, CancelOrderItemRequest request) {
        log.debug("Cancelling order items for orderId: {}", orderId);

        // 주문 존재 확인
        var order = orderMapper.selectById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("주문을 찾을 수 없습니다."));

        // 취소할 상품들 조회 및 검증
        List<OrderItem> itemsToCancel = new ArrayList<>();
        Long cancelAmountTotal = 0L;

        for (Long orderItemId : request.getOrderItemIds()) {
            var orderItem = orderItemMapper.selectById(orderItemId)
                    .orElseThrow(() -> new IllegalArgumentException("주문 상품을 찾을 수 없습니다."));

            // 이미 취소된 상품 확인
            if ("CANCELLED".equals(orderItem.getItemStatus())) {
                throw new IllegalArgumentException("이미 취소된 상품입니다.");
            }

            itemsToCancel.add(orderItem);
            cancelAmountTotal += (orderItem.getPrice() * orderItem.getQuantity());
        }

        // 상품 상태 업데이트
        for (OrderItem item : itemsToCancel) {
            orderItemMapper.updateItemStatus(item.getOrderItemId(), "CANCELLED");
            log.debug("Order item {} status updated to CANCELLED", item.getOrderItemId());
        }

        // PaymentService를 통한 환불 처리
        // - PG사 부분취소 API 호출 (배경 작업)
        // - 카드 환불 우선, 포인트 환불은 남은 금액만
        try {
            paymentService.refundPayment(orderId, cancelAmountTotal);
            log.info("Refund initiated for order {} with amount {}", orderId, cancelAmountTotal);
        } catch (Exception e) {
            log.error("Refund failed for order {}: {}", orderId, e.getMessage(), e);
            throw new IllegalArgumentException("환불 처리 중 오류가 발생했습니다: " + e.getMessage());
        }

        log.info("Order {} partially cancelled. {} items cancelled, refund amount: {}",
                orderId, request.getOrderItemIds().size(), cancelAmountTotal);
    }

    /**
     * 장바구니에서 주문 상품 조회
     */
    private List<OrderItemResponse> getOrderItemsFromCart(List<Long> cartItemIds) {
        List<OrderItemResponse> items = new ArrayList<>();

        for (Long cartItemId : cartItemIds) {
            var cartItem = cartItemMapper.selectById(cartItemId);
            if (cartItem == null) {
                throw new IllegalArgumentException("장바구니 아이템을 찾을 수 없습니다.");
            }

            var product = productMapper.selectById(cartItem.getProductId())
                    .orElseThrow(() -> new IllegalArgumentException("상품을 찾을 수 없습니다."));

            // 재고 확인
            if (product.getStock() < cartItem.getQuantity()) {
                throw new IllegalArgumentException("재고가 부족합니다.");
            }

            items.add(OrderItemResponse.builder()
                    .orderItemId(null)
                    .productId(cartItem.getProductId())
                    .productName(product.getProductName())
                    .price(product.getPrice())
                    .quantity(cartItem.getQuantity())
                    .totalPrice(product.getPrice() * cartItem.getQuantity())
                    .stock(product.getStock())
                    .imageUrl(product.getImageUrl())
                    .itemStatus("COMPLETED")
                    .build());
        }

        return items;
    }

    /**
     * 상품상세에서 주문 상품 조회
     */
    private List<OrderItemResponse> getOrderItemFromProduct(Long productId, Integer quantity) {
        var product = productMapper.selectById(productId)
                .orElseThrow(() -> new IllegalArgumentException("상품을 찾을 수 없습니다."));

        // 재고 확인
        if (product.getStock() < quantity) {
            throw new IllegalArgumentException("재고가 부족합니다.");
        }

        return List.of(OrderItemResponse.builder()
                .orderItemId(null)
                .productId(product.getProductId())
                .productName(product.getProductName())
                .price(product.getPrice())
                .quantity(quantity)
                .totalPrice(product.getPrice() * quantity)
                .stock(product.getStock())
                .imageUrl(product.getImageUrl())
                .itemStatus("COMPLETED")
                .build());
    }

    /**
     * 주문번호 생성 (ORD-YYYYMMDD-NNN)
     * - 100~999 사이의 3자리 숫자 사용
     * - ThreadLocalRandom 사용 (thread-safe)
     */
    private String generateOrderNumber() {
        LocalDateTime now = LocalDateTime.now();
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyyMMdd");
        String datePart = now.format(dateFormatter);

        // ✅ 100~999 사이의 난수 생성 (ThreadLocalRandom 사용 - thread-safe)
        int randomSequence = ThreadLocalRandom.current().nextInt(100, 1000);
        String sequencePart = String.format("%03d", randomSequence);

        return String.format("ORD-%s-%s", datePart, sequencePart);
    }

    /**
     * Order와 OrderItems를 OrderResponse로 변환
     * ✅ 원거래 금액 유지: 환불된 금액과 관계없이 항상 원래 결제 금액 반환
     * - Frontend에서 cancelOrderModal 표시 시 원거래 금액 기준으로 refundAmount 계산
     */
    private OrderResponse buildOrderResponse(Order order, List<OrderItem> orderItems) {
        List<OrderItemResponse> itemResponses = orderItems.stream()
                .map(item -> OrderItemResponse.builder()
                        .orderItemId(item.getOrderItemId())
                        .productId(item.getProductId())
                        .productName(item.getProductName())
                        .price(item.getPrice())
                        .quantity(item.getQuantity())
                        .totalPrice(item.getPrice() * item.getQuantity())
                        .stock(null) // 주문 후에는 현재 재고 정보가 필요 없으므로 null
                        .imageUrl(null)
                        .itemStatus(item.getItemStatus())
                        .build())
                .collect(Collectors.toList());

        return OrderResponse.builder()
                .orderId(order.getOrderId())
                .orderNumber(order.getOrderNumber())
                .totalAmount(order.getTotalAmount())  // ✅ 원거래 총액 유지
                .pointAmount(order.getPointAmount())  // ✅ 원거래 포인트 금액 유지
                .paymentAmount(order.getPaymentAmount())  // ✅ 원거래 카드 결제액 유지
                .orderStatus(order.getOrderStatus())
                .items(itemResponses)
                .shippingInfo(ShippingInfoResponse.builder()
                        .shippingName(order.getShippingName())
                        .shippingPhone(order.getShippingPhone())
                        .shippingAddress(order.getShippingAddress())
                        .build())
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .build();
    }
}
