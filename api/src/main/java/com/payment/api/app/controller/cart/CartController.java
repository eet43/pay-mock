package com.payment.api.app.controller.cart;

import com.payment.api.app.dto.request.cart.AddToCartRequest;
import com.payment.api.app.dto.request.cart.UpdateCartItemRequest;
import com.payment.api.app.dto.response.cart.CartResponse;
import com.payment.api.app.service.cart.CartService;
import com.payment.api.app.common.Response;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * 장바구니 Controller
 */
@RestController
@RequestMapping("/carts")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "장바구니", description = "장바구니 관리 API")
public class CartController {

    private final CartService cartService;
    private static final String SESSION_ID_COOKIE = "CART_SESSION_ID";

    /**
     * 장바구니 조회
     */
    @GetMapping
    @Operation(summary = "장바구니 조회", description = "현재 사용자의 장바구니를 조회합니다")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "조회 성공",
                    content = @Content(schema = @Schema(implementation = Response.class)))
    })
    public ResponseEntity<Response<CartResponse>> getCart(
            HttpServletRequest request) {
        log.debug("장바구니 조회 요청 시작");

        try {
            Long memberId = null;
            String sessionId = getOrCreateSessionId(request);

            CartResponse cartResponse = cartService.getCart(memberId, sessionId);

            log.debug("장바구니 조회 성공 - sessionId: {}", sessionId);
            return ResponseEntity.ok(Response.success("장바구니 조회 성공", cartResponse));
        } catch (Exception e) {
            log.error("장바구니 조회 실패", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Response.error("장바구니 조회 실패", "CART_ERROR"));
        }
    }

    /**
     * 장바구니에 아이템 추가
     */
    @PostMapping("/items")
    @Operation(summary = "장바구니 추가", description = "장바구니에 상품을 추가합니다")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "추가 성공",
                    content = @Content(schema = @Schema(implementation = Response.class))),
            @ApiResponse(responseCode = "400", description = "잘못된 요청"),
            @ApiResponse(responseCode = "404", description = "상품 찾을 수 없음")
    })
    public ResponseEntity<Response<CartResponse>> addToCart(
            @RequestBody AddToCartRequest request,
            HttpServletRequest httpRequest) {
        log.debug("장바구니 추가 요청 시작 - productId: {}, quantity: {}", request.getProductId(), request.getQuantity());

        try {
            // 유효성 검증
            if (request.getProductId() == null || request.getProductId() <= 0) {
                return ResponseEntity.badRequest()
                        .body(Response.error("유효하지 않은 상품 ID입니다", "INVALID_PRODUCT_ID"));
            }

            if (request.getQuantity() == null || request.getQuantity() <= 0) {
                return ResponseEntity.badRequest()
                        .body(Response.error("수량은 1개 이상이어야 합니다", "INVALID_QUANTITY"));
            }

            Long memberId = null;
            String sessionId = getOrCreateSessionId(httpRequest);

            CartResponse cartResponse = cartService.addToCart(
                    memberId,
                    sessionId,
                    request.getProductId(),
                    request.getQuantity()
            );

            log.debug("장바구니 추가 성공 - productId: {}, quantity: {}", request.getProductId(), request.getQuantity());
            return ResponseEntity.ok(Response.success("장바구니에 추가되었습니다", cartResponse));

        } catch (IllegalArgumentException e) {
            log.warn("장바구니 추가 실패 - {}", e.getMessage());
            if (e.getMessage().contains("찾을 수 없습니다")) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Response.error(e.getMessage(), "PRODUCT_NOT_FOUND"));
            }
            return ResponseEntity.badRequest()
                    .body(Response.error(e.getMessage(), "INVALID_REQUEST"));
        } catch (Exception e) {
            log.error("장바구니 추가 중 예외 발생", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Response.error("장바구니 추가 실패", "CART_ERROR"));
        }
    }

    /**
     * 장바구니 아이템 수량 수정
     */
    @PutMapping("/items/{cartItemId}")
    @Operation(summary = "장바구니 아이템 수량 수정", description = "장바구니 아이템의 수량을 변경합니다")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "수정 성공",
                    content = @Content(schema = @Schema(implementation = Response.class))),
            @ApiResponse(responseCode = "400", description = "잘못된 요청"),
            @ApiResponse(responseCode = "404", description = "아이템 찾을 수 없음")
    })
    public ResponseEntity<Response<CartResponse>> updateCartItem(
            @PathVariable Long cartItemId,
            @RequestBody UpdateCartItemRequest request) {
        log.debug("장바구니 아이템 수량 수정 요청 시작 - cartItemId: {}, quantity: {}", cartItemId, request.getQuantity());

        try {
            if (cartItemId == null || cartItemId <= 0) {
                return ResponseEntity.badRequest()
                        .body(Response.error("유효하지 않은 아이템 ID입니다", "INVALID_CART_ITEM_ID"));
            }

            if (request.getQuantity() == null || request.getQuantity() <= 0) {
                return ResponseEntity.badRequest()
                        .body(Response.error("수량은 1개 이상이어야 합니다", "INVALID_QUANTITY"));
            }

            CartResponse cartResponse = cartService.updateCartItem(cartItemId, request.getQuantity());

            log.debug("장바구니 아이템 수량 수정 성공 - cartItemId: {}, quantity: {}", cartItemId, request.getQuantity());
            return ResponseEntity.ok(Response.success("수량이 변경되었습니다", cartResponse));

        } catch (IllegalArgumentException e) {
            log.warn("장바구니 아이템 수량 수정 실패 - {}", e.getMessage());
            if (e.getMessage().contains("찾을 수 없습니다")) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Response.error(e.getMessage(), "CART_ITEM_NOT_FOUND"));
            }
            return ResponseEntity.badRequest()
                    .body(Response.error(e.getMessage(), "INVALID_REQUEST"));
        } catch (Exception e) {
            log.error("장바구니 아이템 수량 수정 중 예외 발생", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Response.error("수량 수정 실패", "CART_ERROR"));
        }
    }

    /**
     * 장바구니 아이템 삭제
     */
    @DeleteMapping("/items/{cartItemId}")
    @Operation(summary = "장바구니 아이템 삭제", description = "장바구니에서 아이템을 삭제합니다")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "삭제 성공",
                    content = @Content(schema = @Schema(implementation = Response.class))),
            @ApiResponse(responseCode = "404", description = "아이템 찾을 수 없음")
    })
    public ResponseEntity<Response<CartResponse>> deleteCartItem(
            @PathVariable Long cartItemId) {
        log.debug("장바구니 아이템 삭제 요청 시작 - cartItemId: {}", cartItemId);

        try {
            if (cartItemId == null || cartItemId <= 0) {
                return ResponseEntity.badRequest()
                        .body(Response.error("유효하지 않은 아이템 ID입니다", "INVALID_CART_ITEM_ID"));
            }

            CartResponse cartResponse = cartService.deleteCartItem(cartItemId);

            log.debug("장바구니 아이템 삭제 성공 - cartItemId: {}", cartItemId);
            return ResponseEntity.ok(Response.success("장바구니에서 삭제되었습니다", cartResponse));

        } catch (IllegalArgumentException e) {
            log.warn("장바구니 아이템 삭제 실패 - {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Response.error(e.getMessage(), "CART_ITEM_NOT_FOUND"));
        } catch (Exception e) {
            log.error("장바구니 아이템 삭제 중 예외 발생", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Response.error("삭제 실패", "CART_ERROR"));
        }
    }

    /**
     * 장바구니 비우기
     */
    @DeleteMapping
    @Operation(summary = "장바구니 비우기", description = "장바구니의 모든 아이템을 제거합니다")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "비우기 성공",
                    content = @Content(schema = @Schema(implementation = Response.class)))
    })
    public ResponseEntity<Response<CartResponse>> clearCart(HttpServletRequest request) {
        log.debug("장바구니 비우기 요청 시작");

        try {
            Long memberId = null;
            String sessionId = getOrCreateSessionId(request);

            CartResponse cartResponse = cartService.clearCart(memberId, sessionId);

            log.debug("장바구니 비우기 성공 - sessionId: {}", sessionId);
            return ResponseEntity.ok(Response.success("장바구니가 비워졌습니다", cartResponse));

        } catch (Exception e) {
            log.error("장바구니 비우기 중 예외 발생", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Response.error("장바구니 비우기 실패", "CART_ERROR"));
        }
    }

    /**
     * 세션 ID 조회 또는 생성
     */
    private String getOrCreateSessionId(HttpServletRequest request) {
        HttpSession session = request.getSession(true);
        String sessionId = (String) session.getAttribute(SESSION_ID_COOKIE);

        if (sessionId == null) {
            sessionId = UUID.randomUUID().toString();
            session.setAttribute(SESSION_ID_COOKIE, sessionId);
            log.debug("새 세션 ID 생성: {}", sessionId);
        }

        return sessionId;
    }
}
