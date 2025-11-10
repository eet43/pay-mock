package com.payment.api.app.dto.response.points;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 적립금 이력 목록 응답 DTO
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PointHistoryListResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "적립금 이력 목록")
    private List<PointHistoryResponse> histories;

    @Schema(description = "전체 이력 개수", example = "100")
    private Long totalCount;

    @Schema(description = "현재 페이지", example = "0")
    private Integer page;

    @Schema(description = "페이지당 항목 수", example = "20")
    private Integer size;

    @Schema(description = "전체 페이지 수", example = "5")
    private Integer totalPages;
}
