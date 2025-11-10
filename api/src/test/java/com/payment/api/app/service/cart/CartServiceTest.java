package com.payment.api.app.service.cart;

import com.payment.api.app.dto.response.cart.CartItemResponse;
import com.payment.api.app.dto.response.cart.CartResponse;
import com.payment.api.app.entity.Cart;
import com.payment.api.app.entity.CartItem;
import com.payment.api.app.entity.Product;
import com.payment.api.app.repository.cart.CartItemMapper;
import com.payment.api.app.repository.cart.CartMapper;
import com.payment.api.app.repository.product.ProductMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;
import static org.mockito.Mockito.*;

/**
 * CartService 단위 테스트
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("CartService 테스트")
class CartServiceTest {

    @Mock
    private CartMapper cartMapper;

    @Mock
    private CartItemMapper cartItemMapper;

    @Mock
    private ProductMapper productMapper;

    @InjectMocks
    private CartServiceImpl cartService;

    private Product testProduct;
    private Cart testCart;
    private CartItem testCartItem;
    private CartItemResponse testCartItemResponse;

    @BeforeEach
    void setUp() {
        // 테스트 상품 생성
        testProduct = Product.builder()
                .productId(1L)
                .productName("테스트 상품")
                .price(10000L)
                .stock(100)
                .description("테스트 설명")
                .imageUrl("https://example.com/test.jpg")
                .createdAt(LocalDateTime.now())
                .build();

        // 테스트 장바구니 생성
        testCart = Cart.builder()
                .cartId(1L)
                .sessionId("test-session-id")
                .totalPrice(20000L)
                .itemCount(1)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        // 테스트 아이템 생성 (Entity)
        testCartItem = CartItem.builder()
                .cartItemId(1L)
                .cartId(1L)
                .productId(1L)
                .quantity(2)
                .unitPrice(10000L)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        // 테스트 아이템 응답 생성 (Response - 상품정보 포함)
        testCartItemResponse = CartItemResponse.builder()
                .cartItemId(1L)
                .productId(1L)
                .productName("테스트 상품")
                .quantity(2)
                .unitPrice(10000L)
                .totalPrice(20000L)
                .stock(100)
                .imageUrl("https://example.com/test.jpg")
                .build();
    }

    @Test
    @DisplayName("TC-1: 장바구니 조회 - 비어있음")
    void testGetCartEmpty() {
        // given
        given(cartMapper.selectBySessionId("test-session")).willReturn(null);

        // when
        CartResponse response = cartService.getCart(null, "test-session");

        // then
        assertNotNull(response);
        assertTrue(response.getCartItems().isEmpty());
        assertEquals(0, response.getItemCount());
        assertEquals(0L, response.getTotalPrice());
    }

    @Test
    @DisplayName("TC-2: 장바구니 조회 - 아이템 있음")
    void testGetCartWithItems() {
        // given
        List<CartItemResponse> cartItemResponses = List.of(testCartItemResponse);

        given(cartMapper.selectBySessionId("test-session")).willReturn(testCart);
        given(cartItemMapper.selectByCartIdWithProduct(1L)).willReturn(cartItemResponses);

        // when
        CartResponse response = cartService.getCart(null, "test-session");

        // then
        assertNotNull(response);
        assertEquals(1L, response.getCartId());
        assertEquals(1, response.getItemCount());
        assertEquals(20000L, response.getTotalPrice());
        assertEquals(1, response.getCartItems().size());
    }

    @Test
    @DisplayName("TC-3: 장바구니에 아이템 추가 - 신규")
    void testAddToCartNew() {
        // given: insert 호출 시 cartId를 2L로 설정하는 Answer 사용
        doAnswer(invocation -> {
            Cart cart = invocation.getArgument(0);
            // useGeneratedKeys를 시뮬레이션: cartId를 설정
            // 하지만 Cart는 immutable이므로 직접 설정 불가
            // 따라서 selectById에서 이 객체를 반환하도록 설정
            return null;
        }).when(cartMapper).insert(argThat(c -> c.getSessionId().equals("new-session")));

        Cart newCartWithId = Cart.builder()
                .cartId(2L)
                .sessionId("new-session")
                .totalPrice(20000L)
                .itemCount(1)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        given(productMapper.selectById(1L)).willReturn(Optional.of(testProduct));
        given(cartMapper.selectBySessionId("new-session")).willReturn(null);
        given(cartMapper.selectById(2L)).willReturn(newCartWithId);
        given(cartItemMapper.selectByCartIdAndProductId(2L, 1L)).willReturn(null);
        given(cartItemMapper.selectByCartId(2L)).willReturn(List.of());
        given(cartItemMapper.selectByCartIdWithProduct(2L)).willReturn(List.of(testCartItemResponse));

        // when
        CartResponse response = cartService.addToCart(null, "new-session", 1L, 2);

        // then
        assertNotNull(response);
        verify(cartMapper).insert(any(Cart.class));
        verify(cartItemMapper).insert(any(CartItem.class));
        verify(cartMapper).update(any(Cart.class));
    }

    @Test
    @DisplayName("TC-4: 장바구니에 아이템 추가 - 기존 상품")
    void testAddToCartExisting() {
        // given
        given(productMapper.selectById(1L)).willReturn(Optional.of(testProduct));
        given(cartMapper.selectBySessionId("test-session")).willReturn(testCart);
        given(cartItemMapper.selectByCartIdAndProductId(1L, 1L)).willReturn(testCartItem);
        given(cartItemMapper.selectByCartId(1L)).willReturn(List.of(testCartItem));
        given(cartMapper.selectById(1L)).willReturn(testCart);
        given(cartItemMapper.selectByCartIdWithProduct(1L)).willReturn(List.of(testCartItemResponse));

        // when
        CartResponse response = cartService.addToCart(null, "test-session", 1L, 3);

        // then
        assertNotNull(response);
        verify(cartItemMapper).update(any(CartItem.class));
        verify(cartMapper).update(any(Cart.class));
    }

    @Test
    @DisplayName("TC-5: 재고 초과 시 에러")
    void testAddToCartExceedsStock() {
        // given
        Product limitedProduct = Product.builder()
                .productId(1L)
                .productName("재고 부족 상품")
                .price(10000L)
                .stock(5)
                .build();

        given(productMapper.selectById(1L)).willReturn(Optional.of(limitedProduct));
        given(cartMapper.selectBySessionId("test-session")).willReturn(testCart);
        // ❌ selectByCartIdAndProductId는 호출되지 않음 (재고 초과로 인한 예외 발생 전)

        // when & then
        // 재고(5) < 요청 수량(10) → IllegalArgumentException 발생
        assertThrows(IllegalArgumentException.class, () ->
                cartService.addToCart(null, "test-session", 1L, 10)
        );
    }

    @Test
    @DisplayName("TC-6: 수량 수정")
    void testUpdateCartItem() {
        // given
        given(cartItemMapper.selectById(1L)).willReturn(testCartItem);
        given(productMapper.selectById(1L)).willReturn(Optional.of(testProduct));
        given(cartItemMapper.selectByCartId(1L)).willReturn(List.of(testCartItem));
        given(cartMapper.selectById(1L)).willReturn(testCart);
        given(cartItemMapper.selectByCartIdWithProduct(1L)).willReturn(List.of(testCartItemResponse));

        // when
        CartResponse response = cartService.updateCartItem(1L, 5);

        // then
        assertNotNull(response);
        verify(cartItemMapper).update(any(CartItem.class));
        verify(cartMapper).update(any(Cart.class));
    }

    @Test
    @DisplayName("TC-7: 수량 수정 실패 - 범위 초과")
    void testUpdateCartItemExceedsStock() {
        // given
        Product limitedProduct = Product.builder()
                .productId(1L)
                .stock(3)
                .build();

        given(cartItemMapper.selectById(1L)).willReturn(testCartItem);
        given(productMapper.selectById(1L)).willReturn(Optional.of(limitedProduct));

        // when & then
        assertThrows(IllegalArgumentException.class, () ->
                cartService.updateCartItem(1L, 10)
        );
    }

    @Test
    @DisplayName("TC-8: 아이템 삭제")
    void testDeleteCartItem() {
        // given
        given(cartItemMapper.selectById(1L)).willReturn(testCartItem);
        given(cartItemMapper.selectByCartId(1L)).willReturn(new ArrayList<>());
        given(cartMapper.selectById(1L)).willReturn(testCart);
        given(cartItemMapper.selectByCartIdWithProduct(1L)).willReturn(new ArrayList<>());

        // when
        CartResponse response = cartService.deleteCartItem(1L);

        // then
        assertNotNull(response);
        verify(cartItemMapper).deleteById(1L);
        verify(cartMapper).delete(1L); // 빈 장바구니 삭제
    }

    @Test
    @DisplayName("TC-9: 장바구니 비우기")
    void testClearCart() {
        // given
        given(cartMapper.selectBySessionId("test-session")).willReturn(testCart);

        // when
        CartResponse response = cartService.clearCart(null, "test-session");

        // then
        assertNotNull(response);
        assertTrue(response.getCartItems().isEmpty());
        assertEquals(0, response.getItemCount());
        assertEquals(0L, response.getTotalPrice());
        verify(cartItemMapper).deleteByCartId(1L);
        verify(cartMapper).delete(1L);
    }

    @Test
    @DisplayName("TC-10: 수량이 0 이하일 때 에러")
    void testAddToCartInvalidQuantity() {
        // given & when & then
        assertThrows(IllegalArgumentException.class, () ->
                cartService.addToCart(null, "test-session", 1L, 0)
        );

        assertThrows(IllegalArgumentException.class, () ->
                cartService.addToCart(null, "test-session", 1L, -1)
        );

        assertThrows(IllegalArgumentException.class, () ->
                cartService.addToCart(null, "test-session", 1L, null)
        );
    }

    @Test
    @DisplayName("TC-11: 상품을 찾을 수 없음")
    void testAddToCartProductNotFound() {
        // given
        given(productMapper.selectById(999L)).willReturn(Optional.empty());

        // when & then
        assertThrows(IllegalArgumentException.class, () ->
                cartService.addToCart(null, "test-session", 999L, 1)
        );
    }

    @Test
    @DisplayName("TC-12: 장바구니 아이템을 찾을 수 없음")
    void testUpdateCartItemNotFound() {
        // given
        given(cartItemMapper.selectById(999L)).willReturn(null);

        // when & then
        assertThrows(IllegalArgumentException.class, () ->
                cartService.updateCartItem(999L, 5)
        );
    }
}
