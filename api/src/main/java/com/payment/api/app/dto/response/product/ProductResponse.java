package com.payment.api.app.dto.response.product;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.apache.ibatis.type.Alias;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 상품 응답 DTO
 * 상품 기본 정보를 반환
 */
@Alias("ProductResponse")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "상품 ID", example = "1")
    private Long productId;

    @Schema(description = "상품명", example = "노트북")
    private String productName;

    @Schema(description = "상품 가격 (원)", example = "1500000")
    private Long price;

    @Schema(description = "재고 수량", example = "10")
    private Integer stock;

    @Schema(description = "상품 설명", example = "고성능 노트북, 최신 사양")
    private String description;

    @Schema(description = "상품 이미지 URL", example = "https://example.com/image.jpg")
    private String imageUrl;

    @Schema(description = "생성일시", example = "2025-10-28T10:00:00")
    private LocalDateTime createdAt;
}
