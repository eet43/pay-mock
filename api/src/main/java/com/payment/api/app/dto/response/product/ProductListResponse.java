package com.payment.api.app.dto.response.product;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.apache.ibatis.type.Alias;

import java.io.Serializable;
import java.util.List;

/**
 * 상품 목록 응답 DTO
 * 페이징 정보를 포함한 상품 목록을 반환
 */
@Alias("ProductListResponse")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductListResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "상품 목록", example = "[]")
    private List<ProductResponse> products;

    @Schema(description = "전체 상품 개수", example = "50")
    private Long totalCount;

    @Schema(description = "현재 페이지 (0-based)", example = "0")
    private Integer page;

    @Schema(description = "페이지당 상품 개수", example = "20")
    private Integer size;

    @Schema(description = "전체 페이지 수", example = "3")
    private Integer totalPages;
}
