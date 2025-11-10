package com.payment.api.app.controller.payment;

import com.payment.api.app.common.Response;
import com.payment.api.app.dto.request.payment.PaymentApproveRequest;
import com.payment.api.app.dto.request.payment.PaymentReadyRequest;
import com.payment.api.app.dto.response.payment.PaymentApproveResponse;
import com.payment.api.app.dto.response.payment.PaymentListResponse;
import com.payment.api.app.dto.response.payment.PaymentReadyResponse;
import com.payment.api.app.entity.Payment;
import com.payment.api.app.service.payment.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import com.payment.api.app.util.SessionUtils;

/**
 * 결제 관리 Controller
 * 결제 준비, 승인, 환불, 결제 내역 조회 API를 담당합니다.
 */
@RestController
@RequestMapping("/payments")
@Slf4j
@RequiredArgsConstructor
@Tag(name = "결제 관리", description = "결제 준비, 승인, 환불, 결제 내역 조회 API")
public class PaymentController {

    private final PaymentService paymentService;

    /**
     * POST /api/payments/ready - 결제 준비 (결제 위젯 초기화)
     * - 결제 ID 생성
     * - PG사 자동 선택 (카드 결제의 경우)
     * - 결제 위젯 설정 정보 반환
     */
    @Operation(
            summary = "결제 준비",
            description = "결제를 위한 준비 단계입니다. 결제 ID를 생성하고 PG사 정보를 반환합니다."
    )
    @Parameters({
            @Parameter(name = "Authorization", description = "세션 (memberId)", required = true),
    })
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "결제 준비 성공",
                    content = @Content(schema = @Schema(implementation = PaymentReadyResponse.class))
            ),
            @ApiResponse(responseCode = "400", description = "결제액이 100원 미만 등 유효하지 않은 요청"),
            @ApiResponse(responseCode = "401", description = "로그인 필수"),
            @ApiResponse(responseCode = "500", description = "PG사 설정 오류")
    })
    @PostMapping("/ready")
    public ResponseEntity<Response<PaymentReadyResponse>> readyPayment(
            @Valid @RequestBody PaymentReadyRequest request) {
        log.info("Payment ready request: totalAmount={}, pointAmount={}, paymentAmount={}, paymentMethod={}",
                request.getTotalAmount(), request.getPointAmount(), request.getPaymentAmount(), request.getPaymentMethod());

        try {
            Long memberId = SessionUtils.getMemberIdRequired();

            PaymentReadyResponse response = paymentService.readyPayment(memberId, request);
            log.info("Payment ready success: paymentId={}, pgCompany={}", response.getPaymentId(), response.getPgCompany());

            return ResponseEntity.ok(Response.success("결제 준비가 완료되었습니다.", response));
        } catch (IllegalArgumentException e) {
            log.warn("Payment ready failed: {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(Response.error(e.getMessage(), "E3001"));
        } catch (RuntimeException e) {
            log.error("Payment ready error", e);
            return ResponseEntity.status(500)
                    .body(Response.error(e.getMessage(), "E3000"));
        }
    }

    /**
     * POST /api/payments/approve - 결제 승인 (최종 결제 처리)
     * - 포인트 차감
     * - 주문 생성
     * - 재고 차감
     * - 결제 데이터 저장
     */
    @Operation(
            summary = "결제 승인",
            description = "결제를 최종 승인합니다. 포인트 차감, 주문 생성, 재고 차감, 결제 데이터 저장이 순차적으로 진행됩니다."
    )
    @Parameters({
            @Parameter(name = "Authorization", description = "세션 (memberId)", required = true),
    })
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "결제 승인 성공",
                    content = @Content(schema = @Schema(implementation = PaymentApproveResponse.class))
            ),
            @ApiResponse(responseCode = "400", description = "결제 승인 실패 (유효하지 않은 요청)"),
            @ApiResponse(responseCode = "401", description = "로그인 필수"),
            @ApiResponse(responseCode = "404", description = "결제 정보를 찾을 수 없음"),
            @ApiResponse(responseCode = "500", description = "PG 승인 API 오류")
    })
    @PostMapping("/approve")
    public ResponseEntity<Response<PaymentApproveResponse>> approvePayment(
            @Valid @RequestBody PaymentApproveRequest request) {
        log.info("Payment approve request: paymentId={}, pgPaymentId={}", request.getPaymentId(), request.getPgPaymentId());

        try {
            Long memberId = SessionUtils.getMemberIdRequired();

            PaymentApproveResponse response = paymentService.approvePayment(memberId, request);
            log.info("Payment approve success: orderId={}, pgPaymentId={}", response.getOrderId(), response.getPgPaymentId());

            return ResponseEntity.ok(Response.success("결제가 승인되었습니다.", response));
        } catch (IllegalArgumentException e) {
            log.warn("Payment approve failed: {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(Response.error(e.getMessage(), "E3002"));
        } catch (RuntimeException e) {
            log.error("Payment approve error", e);
            return ResponseEntity.status(500)
                    .body(Response.error(e.getMessage(), "E3000"));
        }
    }

    /**
     * GET /api/payments - 결제 내역 조회 (마이페이지용, 페이징)
     * 회원의 결제 내역을 페이징으로 조회합니다.
     */
    @Operation(
            summary = "결제 내역 조회",
            description = "회원의 결제 내역을 페이징으로 조회합니다."
    )
    @Parameters({
            @Parameter(name = "page", description = "페이지 번호 (0-based)", required = false, example = "0"),
            @Parameter(name = "size", description = "페이지당 아이템 수", required = false, example = "20"),
            @Parameter(name = "Authorization", description = "세션 (memberId)", required = true),
    })
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "결제 내역 조회 성공",
                    content = @Content(schema = @Schema(implementation = PaymentListResponse.class))
            ),
            @ApiResponse(responseCode = "400", description = "페이지 번호 오류"),
            @ApiResponse(responseCode = "401", description = "로그인 필수")
    })
    @GetMapping
    public ResponseEntity<Response<PaymentListResponse>> getPaymentsByMember(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        log.debug("Getting payment history for page: {}, size: {}", page, size);

        try {
            Long memberId = SessionUtils.getMemberIdRequired();

            PaymentListResponse response = paymentService.getPaymentsByMember(memberId, page, size);
            log.debug("Payment history retrieved: totalCount={}, totalPages={}", response.getTotalCount(), response.getTotalPages());

            return ResponseEntity.ok(Response.success("결제 내역 조회 완료", response));
        } catch (IllegalArgumentException e) {
            log.warn("Payment history retrieval failed: {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(Response.error(e.getMessage(), "E3003"));
        }
    }

    /**
     * GET /api/payments/{paymentId} - 결제 상세 조회
     * 결제 ID로 결제 상세 정보를 조회합니다.
     */
    @Operation(
            summary = "결제 상세 조회",
            description = "결제 ID로 결제 상세 정보를 조회합니다."
    )
    @Parameters({
            @Parameter(name = "paymentId", description = "결제 ID", required = true, example = "PAY-20231201-001"),
            @Parameter(name = "paymentMethod", description = "결제 방법 (CARD, POINT)", required = true, example = "CARD"),
    })
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "조회 성공",
                    content = @Content(schema = @Schema(implementation = Payment.class))
            ),
            @ApiResponse(responseCode = "404", description = "결제 정보를 찾을 수 없음")
    })
    @GetMapping("/{paymentId}")
    public ResponseEntity<Response<Payment>> getPaymentById(
            @PathVariable String paymentId,
            @RequestParam String paymentMethod) {
        log.debug("Getting payment: paymentId={}, paymentMethod={}", paymentId, paymentMethod);

        try {
            Payment payment = paymentService.getPaymentById(paymentId, paymentMethod);

            if (payment == null) {
                log.warn("Payment not found: paymentId={}, paymentMethod={}", paymentId, paymentMethod);
                return ResponseEntity.status(404)
                        .body(Response.error("결제 정보를 찾을 수 없습니다.", "E3004"));
            }

            log.debug("Payment retrieved: paymentId={}, amount={}", paymentId, payment.getAmount());
            return ResponseEntity.ok(Response.success("결제 정보 조회 완료", payment));
        } catch (Exception e) {
            log.error("Error retrieving payment", e);
            return ResponseEntity.status(500)
                    .body(Response.error("결제 정보 조회 중 오류가 발생했습니다.", "E3000"));
        }
    }
}
