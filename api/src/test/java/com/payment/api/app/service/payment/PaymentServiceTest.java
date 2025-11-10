package com.payment.api.app.service.payment;

import com.payment.api.app.dto.request.payment.PaymentApproveRequest;
import com.payment.api.app.dto.request.payment.PaymentReadyRequest;
import com.payment.api.app.dto.response.payment.PaymentApproveResponse;
import com.payment.api.app.dto.response.payment.PaymentListResponse;
import com.payment.api.app.dto.response.payment.PaymentReadyResponse;
import com.payment.api.app.entity.Payment;
import com.payment.api.app.entity.PaymentRefundHistory;
import com.payment.api.app.repository.payment.PaymentMapper;
import com.payment.api.app.repository.payment.PaymentRefundHistoryMapper;
import com.payment.api.app.service.order.OrderService;
import com.payment.api.app.service.payment.gateway.PaymentGateway;
import com.payment.api.app.service.payment.gateway.PaymentGatewayFactory;
import com.payment.api.app.service.points.PointsService;
import com.payment.api.app.service.product.ProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * PaymentService 단위 테스트
 * 결제 준비, 결제 승인, 결제 환불, 결제 내역 조회 등의 기능을 테스트합니다.
 */
@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentMapper paymentMapper;

    @Mock
    private PaymentRefundHistoryMapper refundHistoryMapper;

    @Mock
    private PaymentGatewayFactory gatewayFactory;

    @Mock
    private PaymentGateway paymentGateway;

    @Mock
    private OrderService orderService;

    @Mock
    private PointsService pointsService;

    @Mock
    private ProductService productService;

    @InjectMocks
    private PaymentServiceImpl paymentService;

    private Long memberId;
    private PaymentReadyRequest paymentReadyRequest;
    private PaymentApproveRequest paymentApproveRequest;
    private Payment testCardPayment;
    private Payment testPointPayment;

    @BeforeEach
    void setUp() {
        memberId = 1L;

        // Test data 초기화
        paymentReadyRequest = PaymentReadyRequest.builder()
                .totalAmount(100_000L)
                .pointAmount(30_000L)
                .paymentAmount(70_000L)
                .paymentMethod("CARD")
                .pgCompany(null)  // null이면 자동 선택
                .merchantId("ORD-20231201-001")
                .goodName("테스트상품")
                .buyerName("테스트구매자")
                .memberEmail("test@example.com")
                .memberPhone("010-1234-5678")
                .build();

        paymentApproveRequest = PaymentApproveRequest.builder()
                .paymentId("PAY-20231201-001")
                .totalAmount(100_000L)
                .pointAmount(30_000L)
                .paymentAmount(70_000L)
                .paymentMethod("CARD")
                .pgCompany("INICIS")
                .merchantId("ORD-20231201-001")
                .authToken("AUTH-TOKEN-12345")
                .pgPaymentId("INI-12345")
                .build();

        testCardPayment = Payment.builder()
                .paymentId("PAY-20231201-001")
                .paymentMethod("CARD")
                .orderId(1L)
                .memberId(memberId)
                .pgCompany("INICIS")
                .amount(70_000L)
                .paymentStatus("PENDING")
                .merchantId("ORD-20231201-001")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        testPointPayment = Payment.builder()
                .paymentId("PAY-20231201-001")
                .paymentMethod("POINT")
                .orderId(1L)
                .memberId(memberId)
                .pgCompany(null)
                .amount(30_000L)
                .paymentStatus("PENDING")
                .merchantId("ORD-20231201-001")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    // ========== readyPayment Tests ==========

    /**
     * TC-1: 정상 결제 준비 (카드 + 포인트 하이브리드)
     */
    @Test
    void testReadyPaymentSuccess_HybridPayment() {
        // Given
        when(gatewayFactory.selectPG("CARD")).thenReturn(paymentGateway);
        when(paymentGateway.getCompanyName()).thenReturn("INICIS");
        when(paymentGateway.getAuthRequestInfo(any())).thenReturn(createMockAuthRequestInfo());
        when(paymentMapper.insertPayment(any(Payment.class))).thenReturn(null);

        // When
        PaymentReadyResponse response = paymentService.readyPayment(memberId, paymentReadyRequest);

        // Then
        assertNotNull(response);
        assertNotNull(response.getPaymentId());
        assertEquals(100_000L, response.getTotalAmount());
        assertEquals(30_000L, response.getPointAmount());
        assertEquals(70_000L, response.getPaymentAmount());
        assertEquals("CARD", response.getPaymentMethod());
        assertEquals("INICIS", response.getPgCompany());
        assertNotNull(response.getPgConfig());

        // Verify
        verify(paymentMapper, times(2)).insertPayment(any(Payment.class));  // CARD + POINT
        verify(gatewayFactory, times(1)).selectPG("CARD");
    }

    /**
     * TC-2: 포인트만 결제
     */
    @Test
    void testReadyPaymentSuccess_PointOnly() {
        // Given
        PaymentReadyRequest pointOnlyRequest = PaymentReadyRequest.builder()
                .totalAmount(50_000L)
                .pointAmount(50_000L)
                .paymentAmount(0L)
                .paymentMethod("POINT")
                .pgCompany(null)
                .merchantId("ORD-20231201-002")
                .goodName("테스트상품")
                .buyerName("테스트구매자")
                .memberEmail("test@example.com")
                .memberPhone("010-1234-5678")
                .build();

        when(paymentMapper.insertPayment(any(Payment.class))).thenReturn(null);

        // When
        PaymentReadyResponse response = paymentService.readyPayment(memberId, pointOnlyRequest);

        // Then
        assertNotNull(response);
        assertEquals(50_000L, response.getTotalAmount());
        assertEquals(50_000L, response.getPointAmount());
        assertEquals(0L, response.getPaymentAmount());
        assertEquals("POINT", response.getPaymentMethod());
        assertNull(response.getPgCompany());

        // Verify
        verify(paymentMapper, times(1)).insertPayment(any(Payment.class));  // POINT only
        verify(gatewayFactory, never()).selectPG(any());
    }

    /**
     * TC-3: 최소 결제액 미만 (100원 미만)
     */
    @Test
    void testReadyPaymentFailed_MinimumAmountNotMet() {
        // Given
        PaymentReadyRequest invalidRequest = PaymentReadyRequest.builder()
                .totalAmount(50L)
                .pointAmount(50L)
                .paymentAmount(0L)
                .paymentMethod("CARD")
                .pgCompany(null)
                .merchantId("ORD-20231201-003")
                .goodName("테스트상품")
                .buyerName("테스트구매자")
                .memberEmail("test@example.com")
                .memberPhone("010-1234-5678")
                .build();

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> paymentService.readyPayment(memberId, invalidRequest));

        // Verify
        verify(paymentMapper, never()).insertPayment(any());
    }

    /**
     * TC-4: 카드 결제로 명시적 PG사 지정
     */
    @Test
    void testReadyPaymentSuccess_ExplicitPgCompany() {
        // Given
        PaymentReadyRequest explicitPgRequest = paymentReadyRequest.toBuilder()
                .pgCompany("INICIS")  // 명시적으로 PG사 지정
                .build();

        when(paymentGateway.getCompanyName()).thenReturn("INICIS");
        when(gatewayFactory.getPG("INICIS")).thenReturn(paymentGateway);
        when(paymentGateway.getAuthRequestInfo(any())).thenReturn(createMockAuthRequestInfo());
        when(paymentMapper.insertPayment(any(Payment.class))).thenReturn(null);

        // When
        PaymentReadyResponse response = paymentService.readyPayment(memberId, explicitPgRequest);

        // Then
        assertNotNull(response);
        assertEquals("INICIS", response.getPgCompany());

        // Verify - 명시적 PG사이므로 selectPG 호출 안 함
        verify(gatewayFactory, never()).selectPG(any());
    }

    // ========== approvePayment Tests ==========

    /**
     * TC-5: 정상 결제 승인 (카드 + 포인트)
     */
    @Test
    void testApprovePaymentSuccess_HybridPayment() {
        // Given
        when(paymentMapper.selectById("PAY-20231201-001", "CARD"))
                .thenReturn(Optional.of(testCardPayment));
        when(paymentMapper.selectById("PAY-20231201-001", "POINT"))
                .thenReturn(Optional.of(testPointPayment));
        when(gatewayFactory.getPG("INICIS")).thenReturn(paymentGateway);

        PaymentGateway.PaymentApprovalResponse pgResponse = new PaymentGateway.PaymentApprovalResponse();
        pgResponse.resultCode = "0000";
        pgResponse.resultMsg = "승인 완료";
        pgResponse.pgPaymentId = "INI-12345";
        pgResponse.transactionId = "TXN-12345";
        when(paymentGateway.approve(any())).thenReturn(pgResponse);

        doNothing().when(pointsService).deductPoints(anyLong(), anyLong(), anyString());
        doNothing().when(paymentMapper).updatePaymentStatus(anyString(), anyString(), anyString());
        doNothing().when(paymentMapper).updatePaymentWithPgInfo(anyString(), anyString(), anyString(), anyString());

        // When
        PaymentApproveResponse response = paymentService.approvePayment(memberId, paymentApproveRequest);

        // Then
        assertNotNull(response);
        assertEquals("PAY-20231201-001", response.getPaymentId());
        assertEquals(100_000L, response.getTotalAmount());
        assertEquals("INICIS", response.getPgCompany());
        assertEquals("INI-12345", response.getPgPaymentId());
        assertEquals("APPROVED", response.getPaymentStatus());

        // Verify
        verify(pointsService, times(1)).deductPoints(memberId, 30_000L, "결제: ORD-20231201-001");
        verify(paymentGateway, times(1)).approve(any());
        verify(paymentMapper, times(2)).updatePaymentStatus(anyString(), anyString(), anyString());  // CARD + POINT
    }

    /**
     * TC-6: 카드 결제가 없는 경우 (포인트만)
     */
    @Test
    void testApprovePaymentSuccess_PointOnly() {
        // Given
        PaymentApproveRequest pointOnlyApproveRequest = paymentApproveRequest.toBuilder()
                .pointAmount(100_000L)
                .paymentAmount(0L)
                .build();

        when(paymentMapper.selectById("PAY-20231201-001", "POINT"))
                .thenReturn(Optional.of(testPointPayment));

        doNothing().when(pointsService).deductPoints(anyLong(), anyLong(), anyString());
        doNothing().when(paymentMapper).updatePaymentStatus(anyString(), anyString(), anyString());

        // When
        PaymentApproveResponse response = paymentService.approvePayment(memberId, pointOnlyApproveRequest);

        // Then
        assertNotNull(response);
        assertEquals("APPROVED", response.getPaymentStatus());

        // Verify - PG 게이트웨이 호출 안 함 (카드 결제 없음)
        verify(paymentGateway, never()).approve(any());
        verify(pointsService, times(1)).deductPoints(anyLong(), anyLong(), anyString());
    }

    /**
     * TC-7: 결제 정보를 찾을 수 없음
     */
    @Test
    void testApprovePaymentFailed_PaymentNotFound() {
        // Given
        when(paymentMapper.selectById("PAY-20231201-001", "CARD"))
                .thenReturn(Optional.empty());

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> paymentService.approvePayment(memberId, paymentApproveRequest));

        // Verify
        verify(paymentGateway, never()).approve(any());
    }

    /**
     * TC-8: PG 승인 실패
     */
    @Test
    void testApprovePaymentFailed_PgApprovalError() {
        // Given
        when(paymentMapper.selectById("PAY-20231201-001", "CARD"))
                .thenReturn(Optional.of(testCardPayment));
        when(paymentMapper.selectById("PAY-20231201-001", "POINT"))
                .thenReturn(Optional.of(testPointPayment));
        when(gatewayFactory.getPG("INICIS")).thenReturn(paymentGateway);

        PaymentGateway.PaymentApprovalResponse pgResponse = new PaymentGateway.PaymentApprovalResponse();
        pgResponse.resultCode = "1234";  // 실패 코드
        pgResponse.resultMsg = "승인 거부";
        when(paymentGateway.approve(any())).thenReturn(pgResponse);

        doNothing().when(pointsService).deductPoints(anyLong(), anyLong(), anyString());

        // When & Then
        assertThrows(RuntimeException.class, () -> paymentService.approvePayment(memberId, paymentApproveRequest));

        // Verify - 포인트는 차감되었으므로 롤백되어야 함
        verify(pointsService, times(1)).deductPoints(anyLong(), anyLong(), anyString());
    }

    // ========== refundPayment Tests ==========

    /**
     * TC-9: 정상 환불 (카드 + 포인트)
     */
    @Test
    void testRefundPaymentSuccess_HybridPayment() {
        // Given
        List<Payment> payments = new ArrayList<>();
        payments.add(testCardPayment);
        payments.add(testPointPayment);

        when(paymentMapper.selectByOrderId(1L)).thenReturn(payments);
        doNothing().when(pointsService).refundPoints(anyLong(), anyLong(), anyString());
        doNothing().when(refundHistoryMapper).insertRefundHistory(any(PaymentRefundHistory.class));

        // When
        paymentService.refundPayment(1L, 100_000L);

        // Then - Verify 호출 확인
        verify(pointsService, times(1)).refundPoints(memberId, 30_000L, "주문 취소: ORD-1");
        verify(refundHistoryMapper, times(2)).insertRefundHistory(any(PaymentRefundHistory.class));  // CARD + POINT
    }

    /**
     * TC-10: 부분 환불 (카드만 환불)
     */
    @Test
    void testRefundPaymentSuccess_CardRefundOnly() {
        // Given
        List<Payment> payments = new ArrayList<>();
        payments.add(testCardPayment);
        payments.add(testPointPayment);

        Long partialRefundAmount = 50_000L;  // 70,000원 카드 결제 중 50,000원만 환불

        when(paymentMapper.selectByOrderId(1L)).thenReturn(payments);
        doNothing().when(refundHistoryMapper).insertRefundHistory(any(PaymentRefundHistory.class));

        // When
        paymentService.refundPayment(1L, partialRefundAmount);

        // Then - 포인트는 환불되지 않음 (나머지 금액이 0이 되므로)
        verify(pointsService, never()).refundPoints(anyLong(), anyLong(), anyString());
        verify(refundHistoryMapper, times(1)).insertRefundHistory(any(PaymentRefundHistory.class));  // CARD only
    }

    /**
     * TC-11: 환불 대상 결제 정보 없음
     */
    @Test
    void testRefundPaymentFailed_NoPayment() {
        // Given
        when(paymentMapper.selectByOrderId(1L)).thenReturn(new ArrayList<>());

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> paymentService.refundPayment(1L, 50_000L));

        // Verify
        verify(pointsService, never()).refundPoints(anyLong(), anyLong(), anyString());
    }

    /**
     * TC-12: 유효하지 않은 환불액 (0 이하)
     */
    @Test
    void testRefundPaymentFailed_InvalidRefundAmount() {
        // When & Then
        assertThrows(IllegalArgumentException.class, () -> paymentService.refundPayment(1L, -1000L));

        // Verify
        verify(paymentMapper, never()).selectByOrderId(anyLong());
    }

    // ========== getPaymentsByMember Tests ==========

    /**
     * TC-13: 회원의 결제 내역 조회 성공 (페이징)
     */
    @Test
    void testGetPaymentsByMemberSuccess() {
        // Given
        List<Payment> mockPayments = List.of(
                testCardPayment.toBuilder().updatedAt(LocalDateTime.now()).build(),
                testPointPayment.toBuilder().updatedAt(LocalDateTime.now()).build()
        );

        when(paymentMapper.selectByMemberId(memberId, 0, 20)).thenReturn(mockPayments);
        when(paymentMapper.countByMemberId(memberId)).thenReturn(2L);

        // When
        PaymentListResponse response = paymentService.getPaymentsByMember(memberId, 0, 20);

        // Then
        assertNotNull(response);
        assertEquals(2, response.getPayments().size());
        assertEquals(2L, response.getTotalCount());
        assertEquals(0, response.getPage());
        assertEquals(20, response.getSize());
        assertEquals(1, response.getTotalPages());

        // Verify
        verify(paymentMapper, times(1)).selectByMemberId(memberId, 0, 20);
        verify(paymentMapper, times(1)).countByMemberId(memberId);
    }

    /**
     * TC-14: 유효하지 않은 페이지 번호 (음수)
     */
    @Test
    void testGetPaymentsByMemberFailed_InvalidPage() {
        // When & Then
        assertThrows(IllegalArgumentException.class, () -> paymentService.getPaymentsByMember(memberId, -1, 20));

        // Verify
        verify(paymentMapper, never()).selectByMemberId(anyLong(), anyInt(), anyInt());
    }

    /**
     * TC-15: 페이지 계산 테스트 (totalPages 검증)
     */
    @Test
    void testGetPaymentsByMemberSuccess_PageCalculation() {
        // Given
        List<Payment> mockPayments = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            mockPayments.add(testCardPayment.toBuilder()
                    .paymentId("PAY-20231201-" + i)
                    .build());
        }

        when(paymentMapper.selectByMemberId(memberId, 0, 20)).thenReturn(mockPayments);
        when(paymentMapper.countByMemberId(memberId)).thenReturn(45L);  // 총 45개

        // When
        PaymentListResponse response = paymentService.getPaymentsByMember(memberId, 0, 20);

        // Then - 45 / 20 = 2.25 → ceil = 3 페이지
        assertEquals(3, response.getTotalPages());
        assertEquals(45L, response.getTotalCount());
    }

    // ========== getPaymentById Tests ==========

    /**
     * TC-16: 결제 ID로 조회 성공
     */
    @Test
    void testGetPaymentByIdSuccess() {
        // Given
        when(paymentMapper.selectById("PAY-20231201-001", "CARD"))
                .thenReturn(Optional.of(testCardPayment));

        // When
        Payment payment = paymentService.getPaymentById("PAY-20231201-001", "CARD");

        // Then
        assertNotNull(payment);
        assertEquals("PAY-20231201-001", payment.getPaymentId());
        assertEquals("CARD", payment.getPaymentMethod());
        assertEquals(70_000L, payment.getAmount());

        // Verify
        verify(paymentMapper, times(1)).selectById("PAY-20231201-001", "CARD");
    }

    /**
     * TC-17: 존재하지 않는 결제 ID
     */
    @Test
    void testGetPaymentByIdFailed_NotFound() {
        // Given
        when(paymentMapper.selectById("PAY-20231201-999", "CARD"))
                .thenReturn(Optional.empty());

        // When & Then
        assertThrows(IllegalArgumentException.class,
                () -> paymentService.getPaymentById("PAY-20231201-999", "CARD"));

        // Verify
        verify(paymentMapper, times(1)).selectById("PAY-20231201-999", "CARD");
    }

    // ========== getPaymentsByOrderId Tests ==========

    /**
     * TC-18: 주문 ID로 모든 결제 조회
     */
    @Test
    void testGetPaymentsByOrderIdSuccess() {
        // Given
        List<Payment> mockPayments = List.of(testCardPayment, testPointPayment);
        when(paymentMapper.selectByOrderId(1L)).thenReturn(mockPayments);

        // When
        List<Payment> payments = paymentService.getPaymentsByOrderId(1L);

        // Then
        assertNotNull(payments);
        assertEquals(2, payments.size());
        assertEquals("CARD", payments.get(0).getPaymentMethod());
        assertEquals("POINT", payments.get(1).getPaymentMethod());

        // Verify
        verify(paymentMapper, times(1)).selectByOrderId(1L);
    }

    // ========== savePayment Tests ==========

    /**
     * TC-19: 결제 데이터 저장
     */
    @Test
    void testSavePaymentSuccess() {
        // Given
        doNothing().when(paymentMapper).insertPayment(any(Payment.class));

        // When
        paymentService.savePayment(testCardPayment);

        // Then
        verify(paymentMapper, times(1)).insertPayment(testCardPayment);
    }

    // ========== Helper Methods ==========

    private PaymentGateway.PaymentAuthRequestInfo createMockAuthRequestInfo() {
        PaymentGateway.PaymentAuthRequestInfo info = new PaymentGateway.PaymentAuthRequestInfo();
        info.mid = "INIpayTest";
        info.moduleUrl = "https://stdpay.inicis.com/stdjs/INIStdPay.js";
        info.oid = "ORD-20231201-001";
        info.price = 70_000L;
        info.goodName = "테스트상품";
        info.signature = "test-signature";
        info.verification = "test-verification";
        info.mKey = "test-mkey";
        return info;
    }
}
