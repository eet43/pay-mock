package com.payment.api.app.service.product;

import com.payment.api.app.dto.response.product.ProductListResponse;
import com.payment.api.app.dto.response.product.ProductResponse;

/**
 * 상품 서비스 인터페이스
 * 상품 조회 관련 비즈니스 로직 정의
 */
public interface ProductService {

    /**
     * 상품 목록 조회 (페이징)
     *
     * @param page 페이지 번호 (0-based)
     * @param size 페이지당 상품 개수
     * @return 상품 목록 응답
     */
    ProductListResponse getProducts(int page, int size);

    /**
     * 상품 상세 조회
     *
     * @param productId 상품 ID
     * @return 상품 정보
     */
    ProductResponse getProductById(Long productId);
}
