package com.payment.api.app.dto.response.order;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 주문 목록 응답 DTO (페이징)
 * 마이페이지에서 주문 목록을 조회할 때 사용합니다.
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderListResponse implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "주문 목록")
    private List<OrderResponse> orders;

    @Schema(description = "총 주문 개수", example = "25")
    private Long totalCount;

    @Schema(description = "현재 페이지 (0-based)", example = "0")
    private Integer page;

    @Schema(description = "페이지당 아이템 수", example = "10")
    private Integer size;

    @Schema(description = "총 페이지 수", example = "3")
    private Integer totalPages;
}
