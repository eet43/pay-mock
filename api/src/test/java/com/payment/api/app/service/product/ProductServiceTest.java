package com.payment.api.app.service.product;

import com.payment.api.app.dto.response.product.ProductListResponse;
import com.payment.api.app.dto.response.product.ProductResponse;
import com.payment.api.app.entity.Product;
import com.payment.api.app.repository.product.ProductMapper;
import org.junit.jupiter.api.BeforeEach;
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
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

/**
 * ProductService 단위 테스트
 */
@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductMapper productMapper;

    @InjectMocks
    private ProductServiceImpl productService;

    private List<Product> testProducts;
    private Product testProduct;

    @BeforeEach
    void setUp() {
        // 테스트 데이터 초기화
        testProducts = new ArrayList<>();

        // 샘플 상품 20개 생성 (첫 페이지용)
        for (int i = 1; i <= 20; i++) {
            testProducts.add(Product.builder()
                    .productId((long) i)
                    .productName("상품" + i)
                    .price(1000000L + (i * 10000))
                    .stock(100 - i)
                    .description("설명" + i)
                    .imageUrl("https://example.com/image" + i + ".jpg")
                    .createdAt(LocalDateTime.now().minusDays(i))
                    .build());
        }

        // 단일 상품 (상세 조회용)
        testProduct = Product.builder()
                .productId(1L)
                .productName("노트북")
                .price(1500000L)
                .stock(10)
                .description("고성능 노트북")
                .imageUrl("https://example.com/notebook.jpg")
                .createdAt(LocalDateTime.now())
                .build();
    }

    /**
     * TC-1: 정상 상품 목록 조회 (첫 페이지)
     */
    @Test
    void testGetProductsSuccess_FirstPage() {
        // Given
        int page = 0;
        int size = 20;
        List<Product> products = testProducts.subList(0, 20);

        when(productMapper.selectAll(0, 20)).thenReturn(products);
        when(productMapper.countAll()).thenReturn(50L);

        // When
        ProductListResponse response = productService.getProducts(page, size);

        // Then
        assertNotNull(response);
        assertEquals(50L, response.getTotalCount());
        assertEquals(20, response.getProducts().size());
        assertEquals(0, response.getPage());
        assertEquals(20, response.getSize());
        assertEquals(3, response.getTotalPages()); // (50 + 20 - 1) / 20 = 3

        // Verify
        verify(productMapper, times(1)).selectAll(0, 20);
        verify(productMapper, times(1)).countAll();
    }

    /**
     * TC-2: 정상 상품 목록 조회 (마지막 페이지)
     */
    @Test
    void testGetProductsSuccess_LastPage() {
        // Given
        int page = 2;
        int size = 20;
        List<Product> lastPageProducts = new ArrayList<>();
        lastPageProducts.add(Product.builder()
                .productId(41L)
                .productName("상품41")
                .price(1410000L)
                .stock(59)
                .description("설명41")
                .imageUrl("https://example.com/image41.jpg")
                .createdAt(LocalDateTime.now())
                .build());
        lastPageProducts.add(Product.builder()
                .productId(42L)
                .productName("상품42")
                .price(1420000L)
                .stock(58)
                .description("설명42")
                .imageUrl("https://example.com/image42.jpg")
                .createdAt(LocalDateTime.now())
                .build());

        when(productMapper.selectAll(40, 20)).thenReturn(lastPageProducts);
        when(productMapper.countAll()).thenReturn(50L);

        // When
        ProductListResponse response = productService.getProducts(page, size);

        // Then
        assertNotNull(response);
        assertEquals(50L, response.getTotalCount());
        assertEquals(2, response.getProducts().size());
        assertEquals(2, response.getPage());
        assertEquals(20, response.getSize());
        assertEquals(3, response.getTotalPages());

        // Verify
        verify(productMapper, times(1)).selectAll(40, 20);
        verify(productMapper, times(1)).countAll();
    }

    /**
     * TC-3: 유효하지 않은 페이지 (음수)
     */
    @Test
    void testGetProductsFail_NegativePage() {
        // Given
        int page = -1;
        int size = 20;

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> {
            productService.getProducts(page, size);
        });

        // Verify
        verify(productMapper, never()).selectAll(anyInt(), anyInt());
        verify(productMapper, never()).countAll();
    }

    /**
     * TC-4: 유효하지 않은 페이지 크기 (0)
     */
    @Test
    void testGetProductsFail_ZeroSize() {
        // Given
        int page = 0;
        int size = 0;

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> {
            productService.getProducts(page, size);
        });

        // Verify
        verify(productMapper, never()).selectAll(anyInt(), anyInt());
        verify(productMapper, never()).countAll();
    }

    /**
     * TC-5: 유효하지 않은 페이지 크기 (초과)
     */
    @Test
    void testGetProductsFail_ExceededSize() {
        // Given
        int page = 0;
        int size = 101; // MAX_PAGE_SIZE = 100

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> {
            productService.getProducts(page, size);
        });

        // Verify
        verify(productMapper, never()).selectAll(anyInt(), anyInt());
        verify(productMapper, never()).countAll();
    }

    /**
     * TC-6: 정상 상품 상세 조회
     */
    @Test
    void testGetProductByIdSuccess() {
        // Given
        Long productId = 1L;

        when(productMapper.selectById(productId)).thenReturn(Optional.of(testProduct));

        // When
        ProductResponse response = productService.getProductById(productId);

        // Then
        assertNotNull(response);
        assertEquals(1L, response.getProductId());
        assertEquals("노트북", response.getProductName());
        assertEquals(1500000L, response.getPrice());
        assertEquals(10, response.getStock());
        assertEquals("고성능 노트북", response.getDescription());
        assertEquals("https://example.com/notebook.jpg", response.getImageUrl());

        // Verify
        verify(productMapper, times(1)).selectById(productId);
    }

    /**
     * TC-7: 상품 찾을 수 없음
     */
    @Test
    void testGetProductByIdFail_NotFound() {
        // Given
        Long productId = 999L;

        when(productMapper.selectById(productId)).thenReturn(Optional.empty());

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> {
            productService.getProductById(productId);
        });

        // Verify
        verify(productMapper, times(1)).selectById(productId);
    }

    /**
     * TC-8: 유효하지 않은 productId (null)
     */
    @Test
    void testGetProductByIdFail_NullProductId() {
        // Given
        Long productId = null;

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> {
            productService.getProductById(productId);
        });

        // Verify
        verify(productMapper, never()).selectById(any());
    }

    /**
     * TC-9: 유효하지 않은 productId (음수)
     */
    @Test
    void testGetProductByIdFail_NegativeProductId() {
        // Given
        Long productId = -1L;

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> {
            productService.getProductById(productId);
        });

        // Verify
        verify(productMapper, never()).selectById(any());
    }

    /**
     * TC-10: 페이지 0, size 20 정상 작동
     */
    @Test
    void testGetProductsSuccess_DefaultPagination() {
        // Given
        int page = 0;
        int size = 20;

        when(productMapper.selectAll(0, 20)).thenReturn(testProducts.subList(0, 20));
        when(productMapper.countAll()).thenReturn(50L);

        // When
        ProductListResponse response = productService.getProducts(page, size);

        // Then
        assertNotNull(response);
        assertEquals(0, response.getPage());
        assertEquals(20, response.getSize());
        assertEquals(50L, response.getTotalCount());
        assertEquals(3, response.getTotalPages());

        // Verify
        verify(productMapper, times(1)).selectAll(0, 20);
        verify(productMapper, times(1)).countAll();
    }
}
