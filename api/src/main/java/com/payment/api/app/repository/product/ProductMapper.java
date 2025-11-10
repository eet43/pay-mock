package com.payment.api.app.repository.product;

import com.payment.api.app.entity.Product;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Optional;

/**
 * 상품 Mapper 인터페이스
 * MyBatis를 통한 Product 데이터 접근
 */
@Mapper
public interface ProductMapper {

    /**
     * 페이징을 포함한 상품 목록 조회
     *
     * @param offset 페이징 오프셋 (0부터 시작)
     * @param limit 페이지당 조회 개수
     * @return 상품 목록
     */
    List<Product> selectAll(int offset, int limit);

    /**
     * 상품 ID로 상품 조회
     *
     * @param productId 상품 ID
     * @return 상품 정보 (Optional)
     */
    Optional<Product> selectById(Long productId);

    /**
     * 전체 상품 개수 조회
     *
     * @return 전체 상품 개수
     */
    Long countAll();
}
