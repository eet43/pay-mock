package com.payment.api.app.controller.product;

import com.payment.api.app.common.Response;
import com.payment.api.app.dto.response.product.ProductListResponse;
import com.payment.api.app.dto.response.product.ProductResponse;
import com.payment.api.app.service.product.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 상품 Controller
 * 상품 조회 API를 담당합니다.
 */
@RestController
@RequestMapping("/products")
@Slf4j
@RequiredArgsConstructor
@Tag(name = "상품 관리", description = "상품 조회 API")
public class ProductController {

    private final ProductService productService;

    /**
     * 상품 목록 조회 API
     */
    @Operation(
            summary = "상품 목록 조회",
            description = "상품 목록을 페이징과 함께 조회합니다."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "조회 성공",
                    content = @Content(schema = @Schema(implementation = ProductListResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "유효하지 않은 페이지 번호 또는 크기"
            )
    })
    @GetMapping
    public ResponseEntity<Response<ProductListResponse>> getProducts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        log.debug("상품 목록 조회 요청: page={}, size={}", page, size);

        try {
            ProductListResponse response = productService.getProducts(page, size);
            log.debug("상품 목록 조회 성공: totalCount={}, totalPages={}",
                    response.getTotalCount(), response.getTotalPages());

            return ResponseEntity.ok(
                    Response.success("상품 목록 조회 완료", response)
            );
        } catch (IllegalArgumentException e) {
            log.warn("상품 목록 조회 실패: {}", e.getMessage());

            return ResponseEntity.badRequest()
                    .body(Response.error(e.getMessage(), "E0001"));
        }
    }

    /**
     * 상품 상세 조회 API
     */
    @Operation(
            summary = "상품 상세 조회",
            description = "특정 상품의 상세 정보를 조회합니다."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "조회 성공",
                    content = @Content(schema = @Schema(implementation = ProductResponse.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "상품을 찾을 수 없음"
            )
    })
    @GetMapping("/{productId}")
    public ResponseEntity<Response<ProductResponse>> getProductById(
            @PathVariable Long productId) {

        log.debug("상품 상세 조회 요청: productId={}", productId);

        try {
            ProductResponse response = productService.getProductById(productId);
            log.debug("상품 상세 조회 성공: productId={}, productName={}",
                    response.getProductId(), response.getProductName());

            return ResponseEntity.ok(
                    Response.success("상품 상세 조회 완료", response)
            );
        } catch (IllegalArgumentException e) {
            log.warn("상품 상세 조회 실패: {}", e.getMessage());

            if (e.getMessage().contains("상품을 찾을 수 없습니다")) {
                return ResponseEntity.status(404)
                        .body(Response.error(e.getMessage(), "E0002"));
            }

            return ResponseEntity.badRequest()
                    .body(Response.error(e.getMessage(), "E0001"));
        }
    }
}
