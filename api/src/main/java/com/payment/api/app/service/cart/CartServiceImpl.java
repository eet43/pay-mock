package com.payment.api.app.service.cart;

import com.payment.api.app.dto.response.cart.CartItemResponse;
import com.payment.api.app.dto.response.cart.CartResponse;
import com.payment.api.app.entity.Cart;
import com.payment.api.app.entity.CartItem;
import com.payment.api.app.entity.Product;
import com.payment.api.app.repository.cart.CartItemMapper;
import com.payment.api.app.repository.cart.CartMapper;
import com.payment.api.app.repository.product.ProductMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * 장바구니 서비스 구현
 */
@Service
@Slf4j
@RequiredArgsConstructor
@Transactional
public class CartServiceImpl implements CartService {

    private final CartMapper cartMapper;
    private final CartItemMapper cartItemMapper;
    private final ProductMapper productMapper;

    @Override
    @Transactional(readOnly = true)
    public CartResponse getCart(Long memberId, String sessionId) {
        log.debug("장바구니 조회 시작 - memberId: {}, sessionId: {}", memberId, sessionId);

        Cart cart = null;

        // 로그인 사용자 확인
        if (memberId != null) {
            cart = cartMapper.selectByMemberId(memberId);
        } else if (sessionId != null) {
            cart = cartMapper.selectBySessionId(sessionId);
        }

        // 장바구니가 없으면 빈 응답 반환
        if (cart == null) {
            log.debug("장바구니가 없습니다. 빈 응답 반환");
            return CartResponse.builder()
                    .cartId(null)
                    .cartItems(List.of())
                    .totalPrice(0L)
                    .itemCount(0)
                    .build();
        }

        log.debug("장바구니 조회 성공 - cartId: {}", cart.getCartId());
        return convertToCartResponse(cart);
    }

    @Override
    public CartResponse addToCart(Long memberId, String sessionId, Long productId, Integer quantity) {
        log.info("장바구니 추가 시작 - memberId: {}, sessionId: {}, productId: {}, quantity: {}",
                memberId, sessionId, productId, quantity);

        // 수량 검증
        if (quantity == null || quantity <= 0) {
            throw new IllegalArgumentException("수량은 1개 이상이어야 합니다");
        }

        // 상품 조회 및 재고 확인
        Product product = productMapper.selectById(productId)
                .orElseThrow(() -> new IllegalArgumentException("상품을 찾을 수 없습니다"));
        log.debug("상품 조회 완료 - productId: {}, productName: {}, stock: {}",
                productId, product.getProductName(), product.getStock());

        if (quantity > product.getStock()) {
            throw new IllegalArgumentException("선택한 수량이 재고를 초과합니다");
        }

        // 장바구니 조회 또는 생성
        Cart cart = getOrCreateCart(memberId, sessionId);
        log.debug("장바구니 ID: {}", cart.getCartId());

        // 기존 아이템 확인
        CartItem existingItem = cartItemMapper.selectByCartIdAndProductId(cart.getCartId(), productId);

        if (existingItem != null) {
            // 기존 아이템: 수량 업데이트
            log.debug("기존 아이템 발견 - cartItemId: {}, 기존 quantity: {}",
                    existingItem.getCartItemId(), existingItem.getQuantity());

            int newQuantity = existingItem.getQuantity() + quantity;
            log.info("수량 누적 계산 - 기존: {}, 요청: {}, 신규: {}",
                    existingItem.getQuantity(), quantity, newQuantity);

            if (newQuantity > product.getStock()) {
                throw new IllegalArgumentException("선택한 수량이 재고를 초과합니다");
            }

            existingItem = CartItem.builder()
                    .cartItemId(existingItem.getCartItemId())
                    .cartId(existingItem.getCartId())
                    .productId(existingItem.getProductId())
                    .quantity(newQuantity)
                    .unitPrice(existingItem.getUnitPrice())
                    .updatedAt(LocalDateTime.now())
                    .build();

            log.debug("DB 업데이트 전 - cartItemId: {}, quantity: {}", existingItem.getCartItemId(), existingItem.getQuantity());
            cartItemMapper.update(existingItem);
            log.info("장바구니 아이템 수량 업데이트 완료 - cartItemId: {}, newQuantity: {}",
                    existingItem.getCartItemId(), newQuantity);

            // 검증: DB에 저장된 수량 다시 확인
            CartItem verifyItem = cartItemMapper.selectById(existingItem.getCartItemId());
            log.info("DB 저장 후 검증 - cartItemId: {}, DB quantity: {}",
                    verifyItem.getCartItemId(), verifyItem.getQuantity());
        } else {
            // 신규 아이템 추가
            log.debug("신규 아이템 추가 - productId: {}, quantity: {}", productId, quantity);

            CartItem newItem = CartItem.builder()
                    .cartId(cart.getCartId())
                    .productId(productId)
                    .quantity(quantity)
                    .unitPrice(product.getPrice())
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build();

            cartItemMapper.insert(newItem);
            log.info("장바구니 아이템 추가 완료 - cartItemId: {}, productId: {}, quantity: {}",
                    newItem.getCartItemId(), productId, quantity);
        }

        // 장바구니 합계 계산 및 업데이트
        updateCartTotals(cart.getCartId());

        // 업데이트된 장바구니 반환
        Cart updatedCart = cartMapper.selectById(cart.getCartId());
        log.info("장바구니 추가 완료 - cartId: {}, totalPrice: {}, itemCount: {}",
                updatedCart.getCartId(), updatedCart.getTotalPrice(), updatedCart.getItemCount());
        return convertToCartResponse(updatedCart);
    }

    @Override
    public CartResponse updateCartItem(Long cartItemId, Integer quantity) {
        log.debug("장바구니 아이템 수량 수정 시작 - cartItemId: {}, quantity: {}", cartItemId, quantity);

        // 수량 검증
        if (quantity == null || quantity <= 0) {
            throw new IllegalArgumentException("수량은 1개 이상이어야 합니다");
        }

        // 아이템 조회
        CartItem cartItem = cartItemMapper.selectById(cartItemId);
        if (cartItem == null) {
            throw new IllegalArgumentException("장바구니 아이템을 찾을 수 없습니다");
        }

        // 상품 재고 확인
        Product product = productMapper.selectById(cartItem.getProductId())
                .orElseThrow(() -> new IllegalArgumentException("상품을 찾을 수 없습니다"));

        if (quantity > product.getStock()) {
            throw new IllegalArgumentException("선택한 수량이 재고를 초과합니다");
        }

        // 아이템 수량 업데이트
        CartItem updatedItem = CartItem.builder()
                .cartItemId(cartItem.getCartItemId())
                .cartId(cartItem.getCartId())
                .productId(cartItem.getProductId())
                .quantity(quantity)
                .unitPrice(cartItem.getUnitPrice())
                .updatedAt(LocalDateTime.now())
                .build();

        cartItemMapper.update(updatedItem);
        log.debug("장바구니 아이템 수량 수정 완료 - cartItemId: {}, quantity: {}", cartItemId, quantity);

        // 장바구니 합계 계산 및 업데이트
        updateCartTotals(cartItem.getCartId());

        // 업데이트된 장바구니 반환
        Cart updatedCart = cartMapper.selectById(cartItem.getCartId());
        return convertToCartResponse(updatedCart);
    }

    @Override
    public CartResponse deleteCartItem(Long cartItemId) {
        log.debug("장바구니 아이템 삭제 시작 - cartItemId: {}", cartItemId);

        // 아이템 조회
        CartItem cartItem = cartItemMapper.selectById(cartItemId);
        if (cartItem == null) {
            throw new IllegalArgumentException("장바구니 아이템을 찾을 수 없습니다");
        }

        Long cartId = cartItem.getCartId();

        // 아이템 삭제
        cartItemMapper.deleteById(cartItemId);
        log.debug("장바구니 아이템 삭제 완료 - cartItemId: {}", cartItemId);

        // 장바구니 합계 계산 및 업데이트
        updateCartTotals(cartId);

        // 장바구니에 아이템이 없으면 삭제 (선택사항)
        Cart cart = cartMapper.selectById(cartId);
        if (cart.getItemCount() == 0) {
            cartMapper.delete(cartId);
            log.debug("빈 장바구니 삭제 - cartId: {}", cartId);
            return CartResponse.builder()
                    .cartId(null)
                    .cartItems(List.of())
                    .totalPrice(0L)
                    .itemCount(0)
                    .build();
        }

        // 업데이트된 장바구니 반환
        Cart updatedCart = cartMapper.selectById(cartId);
        return convertToCartResponse(updatedCart);
    }

    @Override
    public CartResponse clearCart(Long memberId, String sessionId) {
        log.debug("장바구니 비우기 시작 - memberId: {}, sessionId: {}", memberId, sessionId);

        Cart cart = null;

        if (memberId != null) {
            cart = cartMapper.selectByMemberId(memberId);
        } else if (sessionId != null) {
            cart = cartMapper.selectBySessionId(sessionId);
        }

        if (cart != null) {
            cartItemMapper.deleteByCartId(cart.getCartId());
            cartMapper.delete(cart.getCartId());
            log.debug("장바구니 비우기 완료 - cartId: {}", cart.getCartId());
        }

        return CartResponse.builder()
                .cartId(null)
                .cartItems(List.of())
                .totalPrice(0L)
                .itemCount(0)
                .build();
    }

    /**
     * 장바구니 조회 또는 생성
     */
    private Cart getOrCreateCart(Long memberId, String sessionId) {
        Cart cart = null;

        if (memberId != null) {
            cart = cartMapper.selectByMemberId(memberId);
        } else if (sessionId != null) {
            cart = cartMapper.selectBySessionId(sessionId);
        }

        if (cart == null) {
            // 신규 장바구니 생성
            LocalDateTime now = LocalDateTime.now();
            String newSessionId = sessionId != null ? sessionId : UUID.randomUUID().toString();

            cart = Cart.builder()
                    .memberId(memberId)
                    .sessionId(newSessionId)
                    .totalPrice(0L)
                    .itemCount(0)
                    .createdAt(now)
                    .updatedAt(now)
                    .build();

            cartMapper.insert(cart);
            log.debug("새 장바구니 생성 - cartId: {}, memberId: {}, sessionId: {}",
                    cart.getCartId(), memberId, newSessionId);

            // insert 후 cartId를 다시 조회 (MyBatis @Options useGeneratedKeys가 설정됨)
            if (cart.getCartId() != null) {
                cart = cartMapper.selectById(cart.getCartId());
            }
        }

        return cart;
    }

    /**
     * 장바구니 합계 계산 및 업데이트
     */
    private void updateCartTotals(Long cartId) {
        List<CartItem> items = cartItemMapper.selectByCartId(cartId);
        log.debug("selectByCartId 조회 결과 - cartId: {}, itemCount: {}", cartId, items.size());

        long totalPrice = 0;
        for (CartItem item : items) {
            long itemTotal = item.getUnitPrice() * item.getQuantity();
            log.info("아이템 가격 계산 - cartItemId: {}, quantity: {}, unitPrice: {}, itemTotal: {}",
                    item.getCartItemId(), item.getQuantity(), item.getUnitPrice(), itemTotal);
            totalPrice += itemTotal;
        }

        log.info("장바구니 합계 계산 완료 - cartId: {}, totalPrice: {}, itemCount: {}",
                cartId, totalPrice, items.size());

        Cart cart = Cart.builder()
                .cartId(cartId)
                .totalPrice(totalPrice)
                .itemCount(items.size())
                .updatedAt(LocalDateTime.now())
                .build();

        cartMapper.update(cart);
        log.info("장바구니 합계 DB 업데이트 완료 - cartId: {}, totalPrice: {}, itemCount: {}",
                cartId, totalPrice, items.size());
    }

    /**
     * Cart를 CartResponse로 변환
     */
    private CartResponse convertToCartResponse(Cart cart) {
        List<CartItemResponse> itemResponses = cartItemMapper.selectByCartIdWithProduct(cart.getCartId());

        return CartResponse.builder()
                .cartId(cart.getCartId())
                .cartItems(itemResponses)
                .totalPrice(cart.getTotalPrice())
                .itemCount(cart.getItemCount())
                .build();
    }
}
