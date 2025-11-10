package com.payment.api.app.service.order;

import com.payment.api.app.dto.request.order.CancelOrderItemRequest;
import com.payment.api.app.dto.request.order.CreateOrderSheetRequest;
import com.payment.api.app.dto.response.cart.CartItemResponse;
import com.payment.api.app.dto.response.order.OrderResponse;
import com.payment.api.app.dto.response.order.OrderSheetResponse;
import com.payment.api.app.entity.Member;
import com.payment.api.app.entity.OrderItem;
import com.payment.api.app.entity.Points;
import com.payment.api.app.entity.Product;
import com.payment.api.app.entity.CartItem;
import com.payment.api.app.repository.cart.CartItemMapper;
import com.payment.api.app.repository.member.MemberMapper;
import com.payment.api.app.repository.order.OrderItemMapper;
import com.payment.api.app.repository.order.OrderMapper;
import com.payment.api.app.repository.points.PointsMapper;
import com.payment.api.app.repository.product.ProductMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("OrderService 단위 테스트")
class OrderServiceTest {

    @Mock
    private OrderMapper orderMapper;

    @Mock
    private OrderItemMapper orderItemMapper;

    @Mock
    private CartItemMapper cartItemMapper;

    @Mock
    private MemberMapper memberMapper;

    @Mock
    private ProductMapper productMapper;

    @Mock
    private PointsMapper pointsMapper;

    @InjectMocks
    private OrderServiceImpl orderService;

    private Member testMember;
    private Product testProduct;
    private Points testPoints;
    private CartItem testCartItem;

    @BeforeEach
    void setUp() {
        testMember = Member.builder()
                .memberId(1L)
                .email("test@example.com")
                .password("password")
                .name("홍길동")
                .phone("010-1234-5678")
                .address("서울시 강남구 테헤란로")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        testProduct = Product.builder()
                .productId(1L)
                .productName("노트북")
                .price(50000L)
                .stock(50)
                .description("고성능 노트북")
                .imageUrl("https://example.com/image.jpg")
                .createdAt(LocalDateTime.now())
                .build();

        testPoints = Points.builder()
                .pointsId(1L)
                .memberId(1L)
                .balance(100000000L)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        testCartItem = CartItem.builder()
                .cartItemId(1L)
                .cartId(1L)
                .productId(1L)
                .quantity(2)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    @Test
    @DisplayName("TC-1: 주문서 생성 (장바구니 선택)")
    void testCreateOrderSheet_WithCartItems() {
        // Given
        Long memberId = 1L;
        CreateOrderSheetRequest request = CreateOrderSheetRequest.builder()
                .cartItemIds(List.of(1L, 2L, 3L))
                .build();

        when(memberMapper.selectById(memberId)).thenReturn(Optional.of(testMember));
        when(cartItemMapper.selectById(1L)).thenReturn(testCartItem);
        when(cartItemMapper.selectById(2L)).thenReturn(testCartItem);
        when(cartItemMapper.selectById(3L)).thenReturn(testCartItem);
        when(productMapper.selectById(1L)).thenReturn(Optional.of(testProduct));
        when(pointsMapper.selectByMemberId(memberId)).thenReturn(Optional.of(testPoints));

        // When
        OrderSheetResponse result = orderService.createOrderSheet(memberId, request);

        // Then
        assertNotNull(result);
        assertEquals(3, result.getItems().size());
        assertEquals(300000L, result.getTotalAmount());
        assertEquals(100000000L, result.getAvailablePoints());
        assertEquals("홍길동", result.getMemberInfo().getName());

        verify(memberMapper, times(1)).selectById(memberId);
        verify(pointsMapper, times(1)).selectByMemberId(memberId);
    }

    @Test
    @DisplayName("TC-2: 주문서 생성 (상품상세 바로주문)")
    void testCreateOrderSheet_WithDirectProduct() {
        // Given
        Long memberId = 1L;
        CreateOrderSheetRequest request = CreateOrderSheetRequest.builder()
                .productId(1L)
                .quantity(2)
                .build();

        when(memberMapper.selectById(memberId)).thenReturn(Optional.of(testMember));
        when(productMapper.selectById(1L)).thenReturn(Optional.of(testProduct));
        when(pointsMapper.selectByMemberId(memberId)).thenReturn(Optional.of(testPoints));

        // When
        OrderSheetResponse result = orderService.createOrderSheet(memberId, request);

        // Then
        assertNotNull(result);
        assertEquals(1, result.getItems().size());
        assertEquals(100000L, result.getTotalAmount());
        assertEquals("노트북", result.getItems().get(0).getProductName());

        verify(memberMapper, times(1)).selectById(memberId);
        verify(productMapper, times(1)).selectById(1L);
    }

    @Test
    @DisplayName("TC-3: 주문 생성 (결제승인 후)")
    void testCreateOrderWithItems() {
        // Given
        Long memberId = 1L;
        OrderSheetResponse orderSheet = OrderSheetResponse.builder()
                .items(List.of(
                        com.payment.api.app.dto.response.order.OrderItemResponse.builder()
                                .productId(1L)
                                .productName("노트북")
                                .price(50000L)
                                .quantity(2)
                                .totalPrice(100000L)
                                .build()
                ))
                .totalAmount(100000L)
                .availablePoints(100000000L)
                .memberInfo(com.payment.api.app.dto.response.order.MemberInfoResponse.builder()
                        .memberId(1L)
                        .name("홍길동")
                        .phone("010-1234-5678")
                        .address("서울시 강남구 테헤란로")
                        .build())
                .build();
        Long pointAmount = 30000L;

        when(productMapper.selectById(1L)).thenReturn(Optional.of(testProduct));

        // When
        OrderResponse result = orderService.createOrderWithItems(memberId, orderSheet, pointAmount);

        // Then
        assertNotNull(result);
        assertNotNull(result.getOrderId());
        assertNotNull(result.getOrderNumber());
        assertEquals(100000L, result.getTotalAmount());
        assertEquals(30000L, result.getPointAmount());
        assertEquals(70000L, result.getPaymentAmount());
        assertEquals("COMPLETED", result.getOrderStatus());

        verify(orderMapper, times(1)).insertOrder(any());
        verify(orderItemMapper, times(1)).insertOrderItem(any());
    }

    @Test
    @DisplayName("TC-4: 주문 상세 조회")
    void testGetOrder() {
        // Given
        Long orderId = 1L;
        com.payment.api.app.entity.Order order = com.payment.api.app.entity.Order.builder()
                .orderId(1L)
                .orderNumber("ORD-20251027-001")
                .memberId(1L)
                .totalAmount(150000L)
                .pointAmount(50000L)
                .paymentAmount(100000L)
                .orderStatus("COMPLETED")
                .shippingName("김수신")
                .shippingPhone("010-9876-5432")
                .shippingAddress("서울시 송파구 올림픽로")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        OrderItem orderItem = OrderItem.builder()
                .orderItemId(1L)
                .orderId(1L)
                .productId(1L)
                .productName("노트북")
                .price(50000L)
                .quantity(2)
                .itemStatus("COMPLETED")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        when(orderMapper.selectById(orderId)).thenReturn(Optional.of(order));
        when(orderItemMapper.selectByOrderId(orderId)).thenReturn(List.of(orderItem));

        // When
        OrderResponse result = orderService.getOrder(orderId);

        // Then
        assertNotNull(result);
        assertEquals(1L, result.getOrderId());
        assertEquals("ORD-20251027-001", result.getOrderNumber());
        assertEquals(1, result.getItems().size());
        assertEquals("김수신", result.getShippingInfo().getShippingName());

        verify(orderMapper, times(1)).selectById(orderId);
        verify(orderItemMapper, times(1)).selectByOrderId(orderId);
    }

    @Test
    @DisplayName("TC-5: 주문 목록 조회 (페이징)")
    void testGetOrdersByMember() {
        // Given
        Long memberId = 1L;
        int page = 0;
        int size = 20;

        com.payment.api.app.entity.Order order = com.payment.api.app.entity.Order.builder()
                .orderId(1L)
                .orderNumber("ORD-20251027-001")
                .memberId(1L)
                .totalAmount(150000L)
                .pointAmount(50000L)
                .paymentAmount(100000L)
                .orderStatus("COMPLETED")
                .shippingName("김수신")
                .shippingPhone("010-9876-5432")
                .shippingAddress("서울시 송파구 올림픽로")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        when(orderMapper.selectByMemberId(memberId, 0, 20)).thenReturn(List.of(order));
        when(orderItemMapper.selectByOrderId(1L)).thenReturn(List.of());

        // When
        List<OrderResponse> result = orderService.getOrdersByMember(memberId, page, size);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("ORD-20251027-001", result.get(0).getOrderNumber());

        verify(orderMapper, times(1)).selectByMemberId(memberId, 0, 20);
        verify(orderItemMapper, times(1)).selectByOrderId(1L);
    }

    @Test
    @DisplayName("TC-6: 부분취소 (상품별)")
    void testCancelOrderItems() {
        // Given
        Long orderId = 1L;
        CancelOrderItemRequest request = CancelOrderItemRequest.builder()
                .orderItemIds(List.of(1L, 2L))
                .cancelReason("상품 불량")
                .build();

        com.payment.api.app.entity.Order order = com.payment.api.app.entity.Order.builder()
                .orderId(1L)
                .build();

        OrderItem orderItem1 = OrderItem.builder()
                .orderItemId(1L)
                .orderId(1L)
                .productId(1L)
                .itemStatus("COMPLETED")
                .build();

        OrderItem orderItem2 = OrderItem.builder()
                .orderItemId(2L)
                .orderId(1L)
                .productId(2L)
                .itemStatus("COMPLETED")
                .build();

        when(orderMapper.selectById(orderId)).thenReturn(Optional.of(order));
        when(orderItemMapper.selectById(1L)).thenReturn(Optional.of(orderItem1));
        when(orderItemMapper.selectById(2L)).thenReturn(Optional.of(orderItem2));

        // When
        orderService.cancelOrderItems(orderId, request);

        // Then
        verify(orderItemMapper, times(2)).updateItemStatus(anyLong(), eq("CANCELLED"));
    }

    @Test
    @DisplayName("TC-7: 재고 초과 시 에러")
    void testCreateOrderSheet_InsufficientStock() {
        // Given
        Long memberId = 1L;
        CreateOrderSheetRequest request = CreateOrderSheetRequest.builder()
                .productId(1L)
                .quantity(100) // 재고(50)보다 많음
                .build();

        Product outOfStockProduct = Product.builder()
                .productId(1L)
                .productName("노트북")
                .price(50000L)
                .stock(50)
                .description("고성능 노트북")
                .imageUrl("https://example.com/image.jpg")
                .createdAt(LocalDateTime.now())
                .build();

        when(memberMapper.selectById(memberId)).thenReturn(Optional.of(testMember));
        when(productMapper.selectById(1L)).thenReturn(Optional.of(outOfStockProduct));

        // When & Then
        assertThrows(IllegalArgumentException.class, () ->
                orderService.createOrderSheet(memberId, request)
        );
    }
}
