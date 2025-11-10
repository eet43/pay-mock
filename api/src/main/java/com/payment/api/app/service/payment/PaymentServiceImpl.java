package com.payment.api.app.service.payment;

import com.payment.api.app.dto.request.payment.PaymentApproveRequest;
import com.payment.api.app.dto.request.payment.PaymentReadyRequest;
import com.payment.api.app.dto.response.payment.PaymentApproveResponse;
import com.payment.api.app.dto.response.payment.PaymentListResponse;
import com.payment.api.app.dto.response.payment.PaymentPgConfigDTO;
import com.payment.api.app.dto.response.payment.PaymentReadyResponse;
import com.payment.api.app.dto.response.order.OrderItemResponse;
import com.payment.api.app.dto.response.order.OrderResponse;
import com.payment.api.app.dto.response.order.ShippingInfoResponse;
import com.payment.api.app.entity.Order;
import com.payment.api.app.entity.OrderItem;
import com.payment.api.app.entity.Payment;
import com.payment.api.app.entity.PaymentRefundHistory;
import com.payment.api.app.entity.PaymentAuthLog;
import com.payment.api.app.entity.PaymentApprovalLog;
import com.payment.api.app.entity.PaymentCancelLog;
import com.payment.api.app.repository.order.OrderItemMapper;
import com.payment.api.app.repository.order.OrderMapper;
import com.payment.api.app.repository.payment.PaymentMapper;
import com.payment.api.app.repository.payment.PaymentRefundHistoryMapper;
import com.payment.api.app.repository.payment.PaymentAuthLogMapper;
import com.payment.api.app.repository.payment.PaymentApprovalLogMapper;
import com.payment.api.app.repository.payment.PaymentCancelLogMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.payment.api.app.repository.product.ProductMapper;
import com.payment.api.app.service.payment.gateway.PaymentGateway;
import com.payment.api.app.service.payment.gateway.PaymentGatewayFactory;
import com.payment.api.app.service.points.PointsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 결제 서비스 구현
 * - 결제 준비: PG사 자동 선택, 결제 위젯 설정
 * - 결제 승인: 포인트 차감 → 주문 생성 → 재고 차감 → 결제 데이터 저장
 * - 결제 환불: 카드 환불 우선 → 포인트 환불 (차감액만)
 */
@Service
@Slf4j
@RequiredArgsConstructor
@Transactional
public class PaymentServiceImpl implements PaymentService {

    private final PaymentMapper paymentMapper;
    private final PaymentRefundHistoryMapper refundHistoryMapper;
    private final PaymentAuthLogMapper authLogMapper;
    private final PaymentApprovalLogMapper approvalLogMapper;
    private final PaymentCancelLogMapper cancelLogMapper;
    private final PaymentGatewayFactory gatewayFactory;
    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final ProductMapper productMapper;
    private final PointsService pointsService;
    private final ObjectMapper objectMapper;

    private static final String PAYMENT_METHOD_CARD = "CARD";
    private static final String PAYMENT_METHOD_POINT = "POINT";
    private static final String PAYMENT_STATUS_PENDING = "PENDING";
    private static final String PAYMENT_STATUS_APPROVED = "APPROVED";
    private static final String PAYMENT_STATUS_CANCELLED = "CANCELLED";

    /**
     * 결제 준비 (결제 위젯 초기화)
     * - 결제 ID 생성 (PAY-YYYYMMDD-NNN)
     * - PG사 자동 선택 (CARD인 경우만)
     * - Payment 엔티티 저장 (status: PENDING)
     * - 결제 위젯 설정 정보 반환
     */
    @Override
    @Transactional
    public PaymentReadyResponse readyPayment(Long memberId, PaymentReadyRequest request) {
        log.info("readyPayment called for memberId: {}, paymentAmount: {}", memberId, request.getPaymentAmount());

        // 검증: 결제액 >= 100원
        if (request.getPaymentAmount() < 100) {
            throw new IllegalArgumentException("최소 결제액(100원)을 넘지 못합니다.");
        }

        // 결제 ID 생성
        String paymentId = generatePaymentId();
        log.debug("Generated payment ID: {}", paymentId);

        // PG사 자동 선택 (CARD인 경우만)
        String pgCompany = request.getPgCompany();
        if (PAYMENT_METHOD_CARD.equals(request.getPaymentMethod())) {
            if (pgCompany == null) {
                PaymentGateway gateway = gatewayFactory.selectPG(PAYMENT_METHOD_CARD);
                pgCompany = gateway.getCompanyName();
                log.info("Selected PG company: {}", pgCompany);
            }
        } else {
            pgCompany = null;  // POINT 결제는 PG사 필요 없음
        }

        // Payment 엔티티 생성 및 저장 (각 결제 방법별로)
        if (request.getPointAmount() > 0) {
            Payment pointPayment = Payment.builder()
                    .paymentId(paymentId)
                    .paymentMethod(PAYMENT_METHOD_POINT)
                    .memberId(memberId)
                    .pgCompany("POINT")  // 포인트 결제는 PG사 대신 "POINT" 사용
                    .amount(request.getPointAmount())
                    .paymentStatus(PAYMENT_STATUS_PENDING)
                    .merchantId(request.getMerchantId())
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build();
            paymentMapper.insertPayment(pointPayment);
            log.debug("Saved POINT payment: {} amount: {}", paymentId, request.getPointAmount());
        }

        if (request.getPaymentAmount() > 0) {
            Payment cardPayment = Payment.builder()
                    .paymentId(paymentId)
                    .paymentMethod(PAYMENT_METHOD_CARD)
                    .memberId(memberId)
                    .pgCompany(pgCompany)
                    .amount(request.getPaymentAmount())
                    .paymentStatus(PAYMENT_STATUS_PENDING)
                    .merchantId(request.getMerchantId())
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build();
            paymentMapper.insertPayment(cardPayment);
            log.debug("Saved CARD payment: {} amount: {} pgCompany: {}", paymentId, request.getPaymentAmount(), pgCompany);
        }

        // PG 결제 위젯 설정 정보 생성
        PaymentReadyResponse response = buildPaymentReadyResponse(paymentId, pgCompany, request);

        log.info("Payment ready completed: paymentId={}, pgCompany={}", paymentId, pgCompany);
        return response;
    }

    /**
     * 결제 승인 (최종 결제 처리)
     * 순서:
     * 1. 포인트 차감 (차감액 > 0일 경우)
     * 2. 주문 생성
     * 3. 재고 차감
     * 4. 결제 데이터 업데이트 (PG 정보, 상태: APPROVED)
     */
    @Override
    @Transactional
    public PaymentApproveResponse approvePayment(Long memberId, PaymentApproveRequest request) {
        log.info("approvePayment called for paymentId: {}, pgCompany: {}", request.getPaymentId(), request.getPgCompany());

        // 1. Payment 데이터 조회 및 검증
        Payment cardPayment = null;
        Payment pointPayment = null;

        if (request.getPaymentAmount() > 0) {
            cardPayment = paymentMapper.selectById(request.getPaymentId(), PAYMENT_METHOD_CARD)
                    .orElseThrow(() -> new IllegalArgumentException("결제 정보를 찾을 수 없습니다."));
        }

        if (request.getPointAmount() > 0) {
            pointPayment = paymentMapper.selectById(request.getPaymentId(), PAYMENT_METHOD_POINT)
                    .orElseThrow(() -> new IllegalArgumentException("포인트 결제 정보를 찾을 수 없습니다."));
        }

        // 2. 포인트 차감 (먼저 처리)
        if (request.getPointAmount() > 0) {
            log.debug("Deducting points: {} for memberId: {}", request.getPointAmount(), memberId);
            pointsService.deductPoints(memberId, request.getPointAmount(),
                    "결제: " + request.getMerchantId());

            // 포인트 결제 상태 업데이트
            paymentMapper.updatePaymentStatus(request.getPaymentId(), PAYMENT_METHOD_POINT, PAYMENT_STATUS_APPROVED);
        }

        // 3. 주문 생성 (PaymentService 내부에서 직접 처리)
        // ⚠️ OrderSheet는 필수 (주문 생성에 반드시 필요)
        if (request.getOrderSheet() == null) {
            log.error("OrderSheet is null - order creation impossible");
            throw new IllegalArgumentException("주문서 데이터가 필요합니다. (OrderSheet is required)");
        }

        Long orderId = null;
        log.debug("Creating order for memberId: {}", memberId);
        try {
            OrderResponse orderResponse = createOrderWithItems(memberId, request.getOrderSheet(), request.getPointAmount());
            orderId = orderResponse.getOrderId();

            // orderId 검증
            if (orderId == null || orderId <= 0) {
                log.error("Order creation failed: orderId is invalid");
                throw new RuntimeException("주문 생성 실패: 유효하지 않은 주문 ID");
            }

            log.debug("Order created successfully: orderId={}", orderId);

            // Payment 레코드에 orderId 저장 (부분취소/전체취소 시 결제 정보 조회용)
            // CARD 결제가 있으면 CARD 레코드 업데이트
            if (request.getPaymentAmount() > 0) {
                paymentMapper.updatePaymentOrderId(request.getPaymentId(), PAYMENT_METHOD_CARD, orderId);
                log.debug("Updated CARD payment record with orderId: {}", orderId);
            }
            // POINT 결제가 있으면 POINT 레코드 업데이트
            if (request.getPointAmount() > 0) {
                paymentMapper.updatePaymentOrderId(request.getPaymentId(), PAYMENT_METHOD_POINT, orderId);
                log.debug("Updated POINT payment record with orderId: {}", orderId);
            }
        } catch (Exception e) {
            log.error("Failed to create order", e);
            throw new RuntimeException("주문 생성 실패: " + e.getMessage(), e);
        }

        // 4. 카드 결제 승인 (PG사 API 호출)
        String pgPaymentId = null;
        String transactionId = null;
        String pgCompany = request.getPgCompany();

        if (request.getPaymentAmount() > 0 && cardPayment != null) {
            // pgCompany가 null인 경우 기본값 설정 (INICIS)
            if (pgCompany == null) {
                pgCompany = "INICIS";
                log.debug("pgCompany is null, using default: {}", pgCompany);
            }

            log.debug("Approving card payment with PG: {}", pgCompany);

            PaymentGateway gateway = gatewayFactory.getPG(pgCompany);
            PaymentGateway.PaymentApprovalRequest pgRequest = new PaymentGateway.PaymentApprovalRequest();
            pgRequest.authToken = request.getAuthToken();
            pgRequest.authUrl = request.getAuthUrl();  // 인증 결과에서 수신한 authUrl 전달
            pgRequest.merchantId = request.getMerchantId();
            pgRequest.amount = request.getPaymentAmount();
            pgRequest.orderId = request.getMerchantId();
            pgRequest.buyerName = request.getMerchantId();  // TODO: 실제 구매자 정보 전달
            pgRequest.buyerEmail = null;  // TODO
            pgRequest.buyerPhone = null;  // TODO

            PaymentGateway.PaymentApprovalResponse pgResponse = gateway.approve(pgRequest);

            // PG 승인 로그 저장
            try {
                String requestJson = objectMapper.writeValueAsString(pgRequest);
                String responseJson = objectMapper.writeValueAsString(pgResponse);

                PaymentApprovalLog approvalLog = PaymentApprovalLog.builder()
                        .paymentId(Long.valueOf(request.getPaymentId()))
                        .requestData(requestJson)
                        .responseData(responseJson)
                        .success(("0000".equals(pgResponse.resultCode) || "00".equals(pgResponse.resultCode)))
                        .build();
                approvalLogMapper.insertApprovalLog(approvalLog);
                log.debug("Saved approval log for paymentId: {}", request.getPaymentId());
            } catch (Exception e) {
                log.warn("Failed to save approval log: {}", e.getMessage());
            }

            if (!"0000".equals(pgResponse.resultCode) && !"00".equals(pgResponse.resultCode)) {
                log.error("PG approval failed: {}", pgResponse.resultMsg);
                throw new RuntimeException("결제 승인 실패: " + pgResponse.resultMsg);
            }

            pgPaymentId = pgResponse.pgPaymentId;
            transactionId = pgResponse.transactionId;

            // 카드 결제 데이터 업데이트 (confirmPrice 포함)
            // ✅ confirmPrice는 승인액 (부분환불 API에서 필요)
            long confirmPrice = pgResponse.approvedAmount != null ? pgResponse.approvedAmount : request.getPaymentAmount();
            paymentMapper.updatePaymentWithPgInfo(request.getPaymentId(), PAYMENT_METHOD_CARD,
                    pgPaymentId, transactionId, confirmPrice);
            paymentMapper.updatePaymentStatus(request.getPaymentId(), PAYMENT_METHOD_CARD, PAYMENT_STATUS_APPROVED);

            log.debug("Card payment approved: pgPaymentId={}, transactionId={}", pgPaymentId, transactionId);
        }

        // 5. 응답 생성
        // ⚠️ orderNumber는 생성된 주문의 orderNumber를 사용해야 함
        // (request.getMerchantId()는 사용자가 전달한 값일 수 있음)
        String generatedOrderNumber = null;
        try {
            // 생성된 주문의 orderNumber 조회
            Order generatedOrder = orderMapper.selectById(orderId)
                    .orElseThrow(() -> new IllegalArgumentException("생성된 주문을 찾을 수 없습니다."));
            generatedOrderNumber = generatedOrder.getOrderNumber();
            log.debug("Retrieved generated order number: {}", generatedOrderNumber);
        } catch (Exception e) {
            log.error("Failed to retrieve generated order number", e);
            generatedOrderNumber = request.getMerchantId(); // Fallback
        }

        PaymentApproveResponse response = PaymentApproveResponse.builder()
                .paymentId(request.getPaymentId())
                .orderId(orderId)
                .orderNumber(generatedOrderNumber)  // ✅ 생성된 주문의 orderNumber 사용
                .totalAmount(request.getTotalAmount())
                .pointAmount(request.getPointAmount())
                .paymentAmount(request.getPaymentAmount())
                .paymentStatus(PAYMENT_STATUS_APPROVED)
                .pgCompany(pgCompany)
                .paymentMethod(request.getPaymentMethod())
                .pgPaymentId(pgPaymentId)
                .paidAt(LocalDateTime.now())
                .createdAt(LocalDateTime.now())
                .build();

        log.info("Payment approved: paymentId={}, orderId={}, orderNumber={}, pgPaymentId={}",
                request.getPaymentId(), orderId, generatedOrderNumber, pgPaymentId);
        return response;
    }

    /**
     * 결제 전체취소
     * - 모든 카드 결제액 환불 (INICIS 전체취소 API)
     * - 모든 포인트 결제액 환불
     * - 환불 이력 저장
     */
    @Override
    @Transactional
    public void totalRefundPayment(Long orderId) {
        log.info("totalRefundPayment called for orderId: {}", orderId);

        // 주문의 결제 정보 조회
        List<Payment> payments = paymentMapper.selectByOrderId(orderId);
        if (payments.isEmpty()) {
            throw new IllegalArgumentException("결제 정보를 찾을 수 없습니다.");
        }

        // 카드 결제 정보 추출
        Payment cardPayment = payments.stream()
                .filter(p -> PAYMENT_METHOD_CARD.equals(p.getPaymentMethod()))
                .findFirst()
                .orElse(null);

        // 포인트 결제 정보 추출
        Payment pointPayment = payments.stream()
                .filter(p -> PAYMENT_METHOD_POINT.equals(p.getPaymentMethod()))
                .findFirst()
                .orElse(null);

        // 1. 카드 전체취소 (INICIS V2 API)
        if (cardPayment != null && cardPayment.getAmount() > 0 && cardPayment.getPgPaymentId() != null) {
            log.debug("Requesting total refund to PG: cardPaymentId={}, amount={}", cardPayment.getPaymentId(), cardPayment.getAmount());

            try {
                PaymentGateway gateway = gatewayFactory.getPG(cardPayment.getPgCompany());
                PaymentGateway.PaymentTotalRefundRequest pgRequest = new PaymentGateway.PaymentTotalRefundRequest();
                pgRequest.pgPaymentId = cardPayment.getPgPaymentId();
                pgRequest.refundReason = "주문 전체취소";

                PaymentGateway.PaymentTotalRefundResponse pgResponse = gateway.totalRefund(pgRequest);

                // PG 취소 로그 저장
                try {
                    String requestJson = objectMapper.writeValueAsString(pgRequest);
                    String responseJson = objectMapper.writeValueAsString(pgResponse);

                    PaymentCancelLog cancelLog = PaymentCancelLog.builder()
                            .paymentId(Long.valueOf(cardPayment.getPaymentId()))
                            .cancelType("USER_CANCEL")
                            .requestData(requestJson)
                            .responseData(responseJson)
                            .success(("00".equals(pgResponse.resultCode) || "0000".equals(pgResponse.resultCode)))
                            .build();
                    cancelLogMapper.insertCancelLog(cancelLog);
                    log.debug("Saved cancel log for paymentId: {}", cardPayment.getPaymentId());
                } catch (Exception e) {
                    log.warn("Failed to save cancel log: {}", e.getMessage());
                }

                if (!"00".equals(pgResponse.resultCode) && !"0000".equals(pgResponse.resultCode)) {
                    log.error("PG total refund failed: {}", pgResponse.resultMsg);
                    throw new RuntimeException("PG 전체취소 실패: " + pgResponse.resultMsg);
                }

                // 환불 이력 저장
                PaymentRefundHistory refundHistory = PaymentRefundHistory.builder()
                        .paymentId(cardPayment.getPaymentId())
                        .paymentMethod(PAYMENT_METHOD_CARD)
                        .orderId(orderId)
                        .refundAmount(cardPayment.getAmount())
                        .refundStatus("APPROVED")
                        .refundReason("주문 전체취소")
                        .build();
                refundHistoryMapper.insertRefundHistory(refundHistory);

                log.info("Card refund completed: orderId={}, amount={}", orderId, cardPayment.getAmount());
            } catch (Exception e) {
                log.error("Card total refund failed for orderId {}: {}", orderId, e.getMessage(), e);
                throw new RuntimeException("카드 환불 실패: " + e.getMessage(), e);
            }
        }

        // 2. 포인트 전체취소
        if (pointPayment != null && pointPayment.getAmount() > 0) {
            log.debug("Refunding all points: {} for memberId: {}", pointPayment.getAmount(), pointPayment.getMemberId());

            try {
                pointsService.refundPoints(pointPayment.getMemberId(), pointPayment.getAmount(),
                        "주문 전체취소: ORD-" + orderId);

                // 환불 이력 저장
                PaymentRefundHistory refundHistory = PaymentRefundHistory.builder()
                        .paymentId(pointPayment.getPaymentId())
                        .paymentMethod(PAYMENT_METHOD_POINT)
                        .orderId(orderId)
                        .refundAmount(pointPayment.getAmount())
                        .refundStatus("APPROVED")
                        .refundReason("주문 전체취소")
                        .build();
                refundHistoryMapper.insertRefundHistory(refundHistory);

                log.info("Points refund completed: orderId={}, amount={}", orderId, pointPayment.getAmount());
            } catch (Exception e) {
                log.error("Points refund failed for orderId {}: {}", orderId, e.getMessage(), e);
                throw new RuntimeException("포인트 환불 실패: " + e.getMessage(), e);
            }
        }

        log.info("Total refund completed: orderId={}", orderId);
    }

    /**
     * 결제 환불 (부분취소)
     * 규칙:
     * 1. 카드 금액 우선 환불: min(원 카드 결제액, 환불액)
     * 2. 포인트 환불 (남은 금액만): min(원 포인트 결제액, 남은 환불액)
     */
    @Override
    @Transactional
    public void refundPayment(Long orderId, Long refundAmount) {
        log.info("refundPayment called for orderId: {}, refundAmount: {}", orderId, refundAmount);

        if (refundAmount <= 0) {
            throw new IllegalArgumentException("환불액은 0보다 커야 합니다.");
        }

        // 주문의 결제 정보 조회
        List<Payment> payments = paymentMapper.selectByOrderId(orderId);
        if (payments.isEmpty()) {
            throw new IllegalArgumentException("결제 정보를 찾을 수 없습니다.");
        }

        // 카드 결제 정보 추출
        Payment cardPayment = payments.stream()
                .filter(p -> PAYMENT_METHOD_CARD.equals(p.getPaymentMethod()))
                .findFirst()
                .orElse(null);

        // 포인트 결제 정보 추출
        Payment pointPayment = payments.stream()
                .filter(p -> PAYMENT_METHOD_POINT.equals(p.getPaymentMethod()))
                .findFirst()
                .orElse(null);

        // ✅ 이전 환불 이력 조회 (누적 환불액 계산)
        long totalCardRefunded = refundHistoryMapper.selectTotalRefundByOrderAndMethod(orderId, PAYMENT_METHOD_CARD);
        long totalPointRefunded = refundHistoryMapper.selectTotalRefundByOrderAndMethod(orderId, PAYMENT_METHOD_POINT);

        log.info("refundPayment - orderId: {}, refundAmount: {}, Previous refunds - Card: {}, Point: {}",
                orderId, refundAmount, totalCardRefunded, totalPointRefunded);

        // ✅ 남은 카드/포인트 잔액 계산
        long remainingCardAmount = (cardPayment != null ? cardPayment.getAmount() : 0) - totalCardRefunded;
        long remainingPointAmount = (pointPayment != null ? pointPayment.getAmount() : 0) - totalPointRefunded;

        log.info("Remaining amounts - Card: {} (original: {}), Point: {} (original: {})",
                remainingCardAmount, (cardPayment != null ? cardPayment.getAmount() : 0),
                remainingPointAmount, (pointPayment != null ? pointPayment.getAmount() : 0));

        long remainingRefund = refundAmount;
        long cardRefundAmount = 0;
        long pointRefundAmount = 0;

        // 1. 카드 환불 (우선, 남은 잔액에서만)
        log.info("Card refund check - cardPayment: {}, remainingCardAmount: {}", cardPayment != null, remainingCardAmount);

        if (cardPayment != null && remainingCardAmount > 0) {
            cardRefundAmount = Math.min(remainingCardAmount, remainingRefund);
            remainingRefund -= cardRefundAmount;

            log.info("🔴 Refunding card: {} from payment: {}, remainingRefund after: {}",
                    cardRefundAmount, cardPayment.getPaymentId(), remainingRefund);

            // PG사에 환불 요청 (배경 작업)
            log.info("🔴 Calling refundCardPayment with amount: {}", cardRefundAmount);
            refundCardPayment(cardPayment, cardRefundAmount);
            log.info("🔴 refundCardPayment call completed");

            // 환불 이력 저장
            PaymentRefundHistory refundHistory = PaymentRefundHistory.builder()
                    .paymentId(cardPayment.getPaymentId())
                    .paymentMethod(PAYMENT_METHOD_CARD)
                    .orderId(orderId)
                    .refundAmount(cardRefundAmount)
                    .refundStatus("PENDING")
                    .refundReason("주문 부분취소")
                    .build();
            refundHistoryMapper.insertRefundHistory(refundHistory);
        }

        // 2. 포인트 환불 (남은 금액만, 남은 잔액에서만)
        if (pointPayment != null && remainingPointAmount > 0 && remainingRefund > 0) {
            pointRefundAmount = Math.min(remainingPointAmount, remainingRefund);

            log.info("Refunding points: {} for memberId: {}, remainingRefund: {}, remainingPointAmount: {}",
                    pointRefundAmount, pointPayment.getMemberId(), remainingRefund, remainingPointAmount);

            // pointsService.refundPoints() 호출하여 포인트 복구
            try {
                pointsService.refundPoints(pointPayment.getMemberId(), pointRefundAmount,
                        "주문 취소: ORD-" + orderId);
                log.info("Points refund succeeded: {} for memberId: {}", pointRefundAmount, pointPayment.getMemberId());
            } catch (Exception e) {
                log.error("Failed to refund points for orderId {}: {}", orderId, e.getMessage(), e);
                // 포인트 환불 실패는 경고만 하고 계속 진행 (카드 환불은 성공)
            }
        } else {
            log.info("Skipping point refund - pointPayment: {}, remainingPointAmount: {}, remainingRefund: {}",
                    pointPayment != null, remainingPointAmount, remainingRefund);
        }

        // 포인트 환불 이력 저장 (포인트가 환불된 경우에만)
        if (pointPayment != null && pointRefundAmount > 0) {
            PaymentRefundHistory refundHistory = PaymentRefundHistory.builder()
                    .paymentId(pointPayment.getPaymentId())
                    .paymentMethod(PAYMENT_METHOD_POINT)
                    .orderId(orderId)
                    .refundAmount(pointRefundAmount)
                    .refundStatus("APPROVED")
                    .refundReason("주문 부분취소")
                    .build();
            refundHistoryMapper.insertRefundHistory(refundHistory);
            log.info("Point refund history saved: refundAmount: {}", pointRefundAmount);
        }

        log.info("Refund completed: orderId={}, cardRefund={}, pointRefund={}, remaining={}",
                orderId, cardRefundAmount, pointRefundAmount, remainingRefund);
    }

    /**
     * 회원의 결제 내역 조회 (페이징)
     */
    @Override
    @Transactional(readOnly = true)
    public PaymentListResponse getPaymentsByMember(Long memberId, int page, int size) {
        log.debug("getPaymentsByMember called: memberId={}, page={}, size={}", memberId, page, size);

        if (page < 0) {
            throw new IllegalArgumentException("유효하지 않은 페이지 번호입니다.");
        }

        int offset = page * size;
        List<Payment> payments = paymentMapper.selectByMemberId(memberId, offset, size);
        long totalCount = paymentMapper.countByMemberId(memberId);

        List<PaymentListResponse.PaymentInfo> paymentInfos = payments.stream()
                .map(this::mapToPaymentInfo)
                .collect(Collectors.toList());

        int totalPages = (int) Math.ceil((double) totalCount / size);

        return PaymentListResponse.builder()
                .payments(paymentInfos)
                .totalCount(totalCount)
                .page(page)
                .size(size)
                .totalPages(totalPages)
                .build();
    }

    /**
     * 결제 ID로 결제 조회
     */
    @Override
    @Transactional(readOnly = true)
    public Payment getPaymentById(String paymentId, String paymentMethod) {
        log.debug("getPaymentById called: paymentId={}, paymentMethod={}", paymentId, paymentMethod);

        return paymentMapper.selectById(paymentId, paymentMethod)
                .orElseThrow(() -> new IllegalArgumentException("결제 정보를 찾을 수 없습니다."));
    }

    /**
     * 주문 ID로 모든 결제 조회
     */
    @Override
    @Transactional(readOnly = true)
    public List<Payment> getPaymentsByOrderId(Long orderId) {
        log.debug("getPaymentsByOrderId called: orderId={}", orderId);
        return paymentMapper.selectByOrderId(orderId);
    }

    /**
     * 결제 데이터 저장 (내부용)
     */
    @Override
    @Transactional
    public void savePayment(Payment payment) {
        log.debug("savePayment called: paymentId={}", payment.getPaymentId());
        paymentMapper.insertPayment(payment);
    }

    // ========== Helper Methods ==========

    /**
     * 결제 ID 생성 (PAY-YYYYMMDD-randomUUID)
     * - UUID 사용으로 중복 방지
     * - 날짜 + UUID 조합으로 조회 성능 + 유일성 보장
     */
    private String generatePaymentId() {
        LocalDateTime now = LocalDateTime.now();
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyyMMdd");
        String datePart = now.format(dateFormatter);

        // UUID의 처음 12자리 사용 (충분한 유일성 + 관리 가능한 길이)
        String uuidPart = UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();

        return String.format("PAY-%s-%s", datePart, uuidPart);
    }

    /**
     * 결제 준비 응답 생성
     */
    private PaymentReadyResponse buildPaymentReadyResponse(String paymentId, String pgCompany, PaymentReadyRequest request) {
        PaymentReadyResponse response = PaymentReadyResponse.builder()
                .paymentId(paymentId)
                .totalAmount(request.getTotalAmount())
                .pointAmount(request.getPointAmount())
                .paymentAmount(request.getPaymentAmount())
                .paymentMethod(request.getPaymentMethod())
                .pgCompany(pgCompany)
                .createdAt(LocalDateTime.now())
                .build();

        // PG 결제 위젯 설정 (CARD인 경우만)
        if (PAYMENT_METHOD_CARD.equals(request.getPaymentMethod()) && pgCompany != null) {
            PaymentGateway gateway = gatewayFactory.getPG(pgCompany);
            PaymentGateway.PaymentAuthRequest authRequest = new PaymentGateway.PaymentAuthRequest();
            authRequest.totalAmount = request.getTotalAmount();
            authRequest.pointAmount = request.getPointAmount();
            authRequest.paymentAmount = request.getPaymentAmount();
            authRequest.merchantId = request.getMerchantId();
            authRequest.goodName = request.getGoodName();
            authRequest.buyerName = request.getBuyerName();
            authRequest.buyerEmail = request.getMemberEmail();
            authRequest.buyerPhone = request.getMemberPhone();
            authRequest.returnUrl = request.getMerchantId();  // TODO: 실제 returnUrl 전달

            PaymentGateway.PaymentAuthRequestInfo authInfo = gateway.getAuthRequestInfo(authRequest);

            PaymentPgConfigDTO pgConfig = PaymentPgConfigDTO.builder()
                    .merchantId(authInfo.mid)
                    .clientKey(authInfo.mid)
                    .orderName(authInfo.goodName)
                    .successUrl(authRequest.returnUrl + "/success")
                    .failUrl(authRequest.returnUrl + "/fail")
                    .cancelUrl(authRequest.returnUrl + "/cancel")
                    .paymentModuleUrl(authInfo.moduleUrl)
                    .build();

            // PG사별로 응답 필드 설정
            PaymentReadyResponse.PaymentReadyResponseBuilder responseBuilder = response.toBuilder()
                    .pgConfig(pgConfig)
                    .mid(authInfo.mid);  // 이니시스와 토스페이 모두 사용 (클라이언트키)

            if ("INICIS".equals(pgCompany)) {
                // ✅ INICIS 공식 SDK 필수 필드
                responseBuilder
                        .signature(authInfo.signature)  // SHA256 해시
                        .verification(authInfo.verification)  // SHA256 해시
                        .mKey(authInfo.mKey)  // SHA256 해시
                        .timestamp(authInfo.timestamp);  // 타임스탬프
                log.info("🟡 INICIS payment ready - mid: {}", authInfo.mid);
            } else if ("TOSS_PAY".equals(pgCompany)) {
                // ✅ TOSS_PAY 공식 SDK 필수 필드
                responseBuilder
                        .clientKey(authInfo.mid);  // clientKey (공개키) - 토스페이용
                log.info("🟡 TOSS_PAY payment ready - clientKey: {}", authInfo.mid);
            }

            response = responseBuilder.build();
        }

        return response;
    }

    /**
     * Payment Entity → PaymentInfo DTO 변환
     */
    private PaymentListResponse.PaymentInfo mapToPaymentInfo(Payment payment) {
        return PaymentListResponse.PaymentInfo.builder()
                .paymentId(payment.getPaymentId())
                .orderId(payment.getOrderId())
                .orderNumber(payment.getMerchantId())
                .totalAmount(payment.getAmount())  // TODO: 실제로는 전체 금액 필요
                .pointAmount(PAYMENT_METHOD_POINT.equals(payment.getPaymentMethod()) ? payment.getAmount() : 0L)
                .paymentAmount(PAYMENT_METHOD_CARD.equals(payment.getPaymentMethod()) ? payment.getAmount() : 0L)
                .paymentStatus(payment.getPaymentStatus())
                .pgCompany(payment.getPgCompany())
                .paymentMethod(payment.getPaymentMethod())
                .paidAt(payment.getUpdatedAt())
                .createdAt(payment.getCreatedAt())
                .build();
    }

    /**
     * 카드 결제 환불 (배경 작업)
     * - PG사에 부분취소 API 호출
     * - 환불 이력 저장
     */
    private void refundCardPayment(Payment payment, Long refundAmount) {
        log.info("🔴 refundCardPayment START - paymentId={}, amount={}, pgPaymentId={}, pgCompany={}",
                payment.getPaymentId(), refundAmount, payment.getPgPaymentId(), payment.getPgCompany());

        // PG사에 환불 요청
        if (payment.getPgPaymentId() == null) {
            log.warn("🔴 PG payment ID not available for refund: paymentId={}", payment.getPaymentId());
            return;
        }

        try {
            PaymentGateway gateway = gatewayFactory.getPG(payment.getPgCompany());
            log.info("🔴 Got gateway for pgCompany: {}", payment.getPgCompany());

            // ✅ 현재 남은 금액 계산 (원거래 - 이미 환불된 금액)
            long totalCardRefunded = refundHistoryMapper.selectTotalRefundByOrderAndMethod(payment.getOrderId(), "CARD");
            long remainingAmount = payment.getAmount() - totalCardRefunded;

            // ✅ INICIS V2 API: confirmPrice = 부분취소 후 남은 금액
            long confirmPriceAfterRefund = remainingAmount - refundAmount;

            log.info("🔴 Card payment details - original: {}, already refunded: {}, current remaining: {}, this refund: {}, confirmPrice after: {}",
                    payment.getAmount(), totalCardRefunded, remainingAmount, refundAmount, confirmPriceAfterRefund);

            PaymentGateway.PaymentRefundRequest pgRequest = new PaymentGateway.PaymentRefundRequest();
            pgRequest.pgPaymentId = payment.getPgPaymentId();
            pgRequest.refundAmount = refundAmount;
            pgRequest.refundReason = "주문 부분취소";
            // ✅ confirmPrice: 부분취소 후 남은 금액 (0 이상일 때만 전송)
            pgRequest.confirmPrice = Math.max(0, confirmPriceAfterRefund);

            log.info("🔴 Calling gateway.refund() with tid={}, amount={}, confirmPrice={}",
                    pgRequest.pgPaymentId, pgRequest.refundAmount, pgRequest.confirmPrice);
            PaymentGateway.PaymentRefundResponse pgResponse = gateway.refund(pgRequest);

            // PG 부분취소 로그 저장
            try {
                String requestJson = objectMapper.writeValueAsString(pgRequest);
                String responseJson = objectMapper.writeValueAsString(pgResponse);

                PaymentCancelLog cancelLog = PaymentCancelLog.builder()
                        .paymentId(Long.valueOf(payment.getPaymentId()))
                        .cancelType("USER_CANCEL")
                        .requestData(requestJson)
                        .responseData(responseJson)
                        .success(("00".equals(pgResponse.resultCode) || "0000".equals(pgResponse.resultCode)))
                        .build();
                cancelLogMapper.insertCancelLog(cancelLog);
                log.debug("Saved partial cancel log for paymentId: {}", payment.getPaymentId());
            } catch (Exception e) {
                log.warn("Failed to save partial cancel log: {}", e.getMessage());
            }

            log.info("🔴 PG refund response received: resultCode={}, resultMsg={}", pgResponse.resultCode, pgResponse.resultMsg);

            if (!"00".equals(pgResponse.resultCode) && !"0000".equals(pgResponse.resultCode)) {
                log.error("🔴 PG refund failed: {}", pgResponse.resultMsg);
                // 부분취소 실패는 로그만 기록하고 계속 진행 (포인트 환불은 성공)
                return;
            }

            log.info("🔴 ✅ Card refund successfully requested to PG: paymentId={}, amount={}", payment.getPaymentId(), refundAmount);
        } catch (Exception e) {
            log.error("🔴 Failed to request card refund to PG: {}", e.getMessage(), e);
            // 배경 작업 실패는 로그만 기록하고 계속 진행
        }
    }

    /**
     * 처리 순서:
     * 1. 재고 재확인
     * 2. 최소 결제액 검증
     * 3. 주문번호 생성
     * 4. Order 엔티티 저장
     * 5. OrderItem 엔티티들 저장
     * 6. OrderResponse 생성 및 반환
     */
    private OrderResponse createOrderWithItems(Long memberId, com.payment.api.app.dto.response.order.OrderSheetResponse orderSheet, Long pointAmount) {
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
        java.util.List<OrderItem> orderItems = new java.util.ArrayList<>();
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
     * Order와 OrderItems를 OrderResponse로 변환
     */
    private OrderResponse buildOrderResponse(Order order, java.util.List<OrderItem> orderItems) {
        java.util.List<OrderItemResponse> itemResponses = orderItems.stream()
                .map(item -> OrderItemResponse.builder()
                        .orderItemId(item.getOrderItemId())
                        .productId(item.getProductId())
                        .productName(item.getProductName())
                        .price(item.getPrice())
                        .quantity(item.getQuantity())
                        .totalPrice(item.getPrice() * item.getQuantity())
                        .stock(null)
                        .imageUrl(null)
                        .itemStatus(item.getItemStatus())
                        .build())
                .collect(java.util.stream.Collectors.toList());

        return OrderResponse.builder()
                .orderId(order.getOrderId())
                .orderNumber(order.getOrderNumber())
                .totalAmount(order.getTotalAmount())
                .pointAmount(order.getPointAmount())
                .paymentAmount(order.getPaymentAmount())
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

    /**
     * 주문번호 생성 (ORD-YYYYMMDD-NNN)
     */
    private String generateOrderNumber() {
        LocalDateTime now = LocalDateTime.now();
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyyMMdd");
        String datePart = now.format(dateFormatter);

        // 간단한 시퀀스 (실제로는 데이터베이스 시퀀스 사용 권장)
        String sequencePart = String.format("%03d", (int) (System.nanoTime() % 1000));

        return String.format("ORD-%s-%s", datePart, sequencePart);
    }

    /**
     * 인증 토큰을 마스킹 (보안)
     * 예: "abc123def456" → "abc...456"
     */
    private String maskAuthToken(String authToken) {
        if (authToken == null || authToken.length() < 10) {
            return "***";
        }
        String prefix = authToken.substring(0, 3);
        String suffix = authToken.substring(authToken.length() - 3);
        return prefix + "..." + suffix;
    }
}
