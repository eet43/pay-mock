package com.payment.api.app.service.product;

import com.payment.api.app.dto.response.product.ProductListResponse;
import com.payment.api.app.dto.response.product.ProductResponse;
import com.payment.api.app.entity.Product;
import com.payment.api.app.repository.product.ProductMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 상품 서비스 구현
 * 상품 조회 관련 비즈니스 로직 구현
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductMapper productMapper;

    /**
     * 페이징 설정 상수
     */
    private static final int MAX_PAGE_SIZE = 100;

    @Override
    public ProductListResponse getProducts(int page, int size) {
        // 페이지 유효성 검증
        validatePagination(page, size);

        // offset 계산 (0-based)
        int offset = page * size;

        // 상품 목록 조회
        List<Product> products = productMapper.selectAll(offset, size);
        List<ProductResponse> productResponses = products.stream()
                .map(this::convertToResponse)
                .toList();

        // 전체 상품 개수 조회
        Long totalCount = productMapper.countAll();

        // 전체 페이지 수 계산
        Integer totalPages = (int) Math.ceil((double) totalCount / size);

        log.debug("상품 목록 조회 완료: page={}, size={}, totalCount={}, totalPages={}",
                page, size, totalCount, totalPages);

        // 응답 반환
        return ProductListResponse.builder()
                .products(productResponses)
                .totalCount(totalCount)
                .page(page)
                .size(size)
                .totalPages(totalPages)
                .build();
    }

    @Override
    public ProductResponse getProductById(Long productId) {
        // productId 유효성 검증
        if (productId == null || productId <= 0) {
            throw new IllegalArgumentException("유효하지 않은 상품 ID입니다.");
        }

        // 상품 조회
        Product product = productMapper.selectById(productId)
                .orElseThrow(() -> {
                    log.warn("상품을 찾을 수 없습니다: productId={}", productId);
                    return new IllegalArgumentException("상품을 찾을 수 없습니다.");
                });

        log.debug("상품 상세 조회 완료: productId={}", productId);

        // 응답 반환
        return convertToResponse(product);
    }

    /**
     * 페이징 파라미터 유효성 검증
     *
     * @param page 페이지 번호
     * @param size 페이지 크기
     * @throws IllegalArgumentException 유효하지 않은 파라미터인 경우
     */
    private void validatePagination(int page, int size) {
        if (page < 0) {
            throw new IllegalArgumentException("유효하지 않은 페이지 번호입니다.");
        }

        if (size <= 0 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("유효하지 않은 페이지 크기입니다.");
        }
    }

    /**
     * Product Entity를 ProductResponse DTO로 변환
     *
     * @param product Product 엔티티
     * @return ProductResponse DTO
     */
    private ProductResponse convertToResponse(Product product) {
        return ProductResponse.builder()
                .productId(product.getProductId())
                .productName(product.getProductName())
                .price(product.getPrice())
                .stock(product.getStock())
                .description(product.getDescription())
                .imageUrl(product.getImageUrl())
                .createdAt(product.getCreatedAt())
                .build();
    }
}
