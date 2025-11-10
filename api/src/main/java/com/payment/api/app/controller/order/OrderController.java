package com.payment.api.app.controller.order;

import com.payment.api.app.common.Response;
import com.payment.api.app.dto.request.order.CancelOrderItemRequest;
import com.payment.api.app.dto.request.order.CreateOrderSheetRequest;
import com.payment.api.app.dto.response.order.OrderListResponse;
import com.payment.api.app.dto.response.order.OrderResponse;
import com.payment.api.app.dto.response.order.OrderSheetResponse;
import com.payment.api.app.service.order.OrderService;
import com.payment.api.app.util.SessionUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 주문 관리 Controller
 */
@RestController
@RequestMapping("/orders")
@Slf4j
@RequiredArgsConstructor
@Tag(name = "주문 관리", description = "주문서 및 주문 API")
public class OrderController {

    private final OrderService orderService;

    /**
     * POST /api/orders/sheet - 주문서 생성 (조회만, DB 저장 X)
     */
    @Operation(
            summary = "주문서 생성",
            description = "장바구니 또는 상품상세에서 주문서를 조회합니다. (DB 저장 X)"
    )
    @Parameters({
            @Parameter(name = "Authorization", description = "세션 (memberId)", required = true),
    })
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "주문서 생성 성공",
                    content = @Content(schema = @Schema(implementation = OrderSheetResponse.class))
            ),
            @ApiResponse(responseCode = "400", description = "요청 데이터 오류"),
            @ApiResponse(responseCode = "401", description = "로그인 필수"),
            @ApiResponse(responseCode = "404", description = "회원/상품 없음")
    })
    @PostMapping("/sheet")
    public Response<OrderSheetResponse> createOrderSheet(
            @RequestBody CreateOrderSheetRequest request) {
        log.debug("Creating order sheet: {}", request);

        // 세션에서 memberId 추출
        Long memberId = SessionUtils.getMemberIdRequired();

        OrderSheetResponse result = orderService.createOrderSheet(memberId, request);
        return Response.success("주문서 생성 완료", result);
    }

    /**
     * GET /api/orders/{orderId} - 주문 상세 조회
     */
    @Operation(
            summary = "주문 상세 조회",
            description = "주문 ID로 주문 상세 정보를 조회합니다."
    )
    @Parameters({
            @Parameter(name = "orderId", description = "주문 ID", required = true, example = "1"),
    })
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "조회 성공",
                    content = @Content(schema = @Schema(implementation = OrderResponse.class))
            ),
            @ApiResponse(responseCode = "404", description = "주문 없음")
    })
    @GetMapping("/{orderId}")
    public Response<OrderResponse> getOrder(@PathVariable Long orderId) {
        log.debug("Getting order with orderId: {}", orderId);

        OrderResponse result = orderService.getOrder(orderId);
        return Response.success("주문 상세 조회 완료", result);
    }

    /**
     * GET /api/orders - 주문 목록 조회 (마이페이지용, 페이징)
     */
    @Operation(
            summary = "주문 목록 조회",
            description = "회원의 주문 목록을 조회합니다. (페이징)"
    )
    @Parameters({
            @Parameter(name = "page", description = "페이지 번호 (0-based)", required = false, example = "0"),
            @Parameter(name = "size", description = "페이지당 아이템 수", required = false, example = "20"),
    })
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "조회 성공",
                    content = @Content(schema = @Schema(implementation = OrderListResponse.class))
            ),
            @ApiResponse(responseCode = "400", description = "페이지 번호 오류"),
            @ApiResponse(responseCode = "401", description = "로그인 필수")
    })
    @GetMapping
    public Response<OrderListResponse> getOrdersByMember(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        log.debug("Getting orders for page: {}, size: {}", page, size);

        // 세션에서 memberId 추출
        Long memberId = SessionUtils.getMemberIdRequired();

        OrderListResponse result = orderService.getOrdersByMemberWithPaging(memberId, page, size);
        return Response.success("주문 목록 조회 완료", result);
    }

    /**
     * POST /api/orders/{orderId}/cancel-items - 주문 부분취소 (상품별)
     */
    @Operation(
            summary = "주문 부분취소",
            description = "주문의 특정 상품(orderItem)들을 취소합니다. (상품별 취소)"
    )
    @Parameters({
            @Parameter(name = "orderId", description = "주문 ID", required = true, example = "1"),
    })
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "취소 성공"),
            @ApiResponse(responseCode = "400", description = "취소 실패 (이미 취소된 상품 등)"),
            @ApiResponse(responseCode = "404", description = "주문/상품 없음"),
    })
    @PostMapping("/{orderId}/cancel-items")
    public Response<Void> cancelOrderItems(
            @PathVariable Long orderId,
            @RequestBody CancelOrderItemRequest request) {
        log.debug("Cancelling order items for orderId: {}", orderId);

        orderService.cancelOrderItems(orderId, request);
        return Response.success("주문 부분취소 완료", null);
    }

    /**
     * POST /api/orders/{orderId}/cancel-all - 주문 전체취소 (모든 상품 취소)
     */
    @Operation(
            summary = "주문 전체취소",
            description = "주문의 모든 상품을 한 번에 취소합니다. (INICIS V2 전체취소 API 사용)"
    )
    @Parameters({
            @Parameter(name = "orderId", description = "주문 ID", required = true, example = "1"),
    })
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "취소 성공"),
            @ApiResponse(responseCode = "400", description = "취소 실패 (이미 취소된 상품 포함 등)"),
            @ApiResponse(responseCode = "404", description = "주문 없음"),
            @ApiResponse(responseCode = "500", description = "환불 처리 중 오류"),
    })
    @PostMapping("/{orderId}/cancel-all")
    public Response<Void> cancelOrderAll(@PathVariable Long orderId) {
        log.debug("Cancelling entire order for orderId: {}", orderId);

        orderService.cancelOrderAll(orderId);
        return Response.success("주문 전체취소 완료", null);
    }
}
