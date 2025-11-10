package com.payment.api.app.controller.points;

import com.payment.api.app.common.Response;
import com.payment.api.app.dto.response.points.PointHistoryListResponse;
import com.payment.api.app.dto.response.points.PointsResponse;
import com.payment.api.app.service.points.PointsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.SessionAttribute;

/**
 * 적립금 Controller
 * 적립금 조회 및 이력 조회 API를 담당합니다.
 */
@RestController
@RequestMapping("/points")
@Slf4j
@RequiredArgsConstructor
@Tag(name = "적립금 관리", description = "적립금 조회 및 이력 관리 API")
public class PointsController {

    private final PointsService pointsService;

    /**
     * 적립금 잔액 조회 API
     */
    @Operation(
            summary = "적립금 잔액 조회",
            description = "로그인한 회원의 현재 적립금 잔액을 조회합니다."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "조회 성공",
                    content = @Content(schema = @Schema(implementation = PointsResponse.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "로그인이 필요합니다."
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "회원을 찾을 수 없습니다."
            )
    })
    @GetMapping
    public ResponseEntity<Response<PointsResponse>> getBalance(
            @SessionAttribute(name = "memberId", required = false) Long memberId) {

        // 세션 확인
        if (memberId == null) {
            log.warn("로그인되지 않은 사용자의 적립금 조회 시도");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Response.error("로그인이 필요합니다.", "E0401"));
        }

        log.debug("적립금 잔액 조회 요청: memberId={}", memberId);

        try {
            PointsResponse response = pointsService.getBalance(memberId);
            log.debug("적립금 잔액 조회 성공: memberId={}, balance={}", memberId, response.getBalance());

            return ResponseEntity.ok(
                    Response.success("적립금 잔액 조회 완료", response)
            );
        } catch (IllegalArgumentException e) {
            log.warn("적립금 잔액 조회 실패: {}", e.getMessage());

            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Response.error(e.getMessage(), "E0002"));
        }
    }

    /**
     * 사용 가능한 적립금 조회 API
     */
    @Operation(
            summary = "사용 가능 적립금 조회",
            description = "주문서 화면에서 사용 가능한 적립금을 조회합니다."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "조회 성공"
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "로그인이 필요합니다."
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "회원을 찾을 수 없습니다."
            )
    })
    @GetMapping("/available")
    public ResponseEntity<Response<java.util.Map<String, Long>>> getAvailableAmount(
            @SessionAttribute(name = "memberId", required = false) Long memberId) {

        // 세션 확인
        if (memberId == null) {
            log.warn("로그인되지 않은 사용자의 사용 가능 적립금 조회 시도");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Response.error("로그인이 필요합니다.", "E0401"));
        }

        log.debug("사용 가능 적립금 조회 요청: memberId={}", memberId);

        try {
            Long availableAmount = pointsService.getAvailableAmount(memberId);
            log.debug("사용 가능 적립금 조회 성공: memberId={}, availableAmount={}", memberId, availableAmount);

            var data = java.util.Map.of("availableAmount", availableAmount);
            return ResponseEntity.ok(
                    Response.success("사용 가능 적립금 조회 완료", data)
            );
        } catch (IllegalArgumentException e) {
            log.warn("사용 가능 적립금 조회 실패: {}", e.getMessage());

            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Response.error(e.getMessage(), "E0002"));
        }
    }

    /**
     * 적립금 이력 조회 API (마이페이지용)
     */
    @Operation(
            summary = "적립금 이력 조회",
            description = "마이페이지에서 적립금 변동 이력을 조회합니다."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "조회 성공",
                    content = @Content(schema = @Schema(implementation = PointHistoryListResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "유효하지 않은 페이지 번호 또는 타입"
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "로그인이 필요합니다."
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "회원을 찾을 수 없습니다."
            )
    })
    @GetMapping("/history")
    public ResponseEntity<Response<PointHistoryListResponse>> getHistory(
            @SessionAttribute(name = "memberId", required = false) Long memberId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "ALL") String type) {

        // 세션 확인
        if (memberId == null) {
            log.warn("로그인되지 않은 사용자의 적립금 이력 조회 시도");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Response.error("로그인이 필요합니다.", "E0401"));
        }

        log.debug("적립금 이력 조회 요청: memberId={}, page={}, size={}, type={}", memberId, page, size, type);

        try {
            PointHistoryListResponse response = pointsService.getHistory(memberId, page, size, type);
            log.debug("적립금 이력 조회 성공: memberId={}, totalCount={}, totalPages={}",
                    memberId, response.getTotalCount(), response.getTotalPages());

            return ResponseEntity.ok(
                    Response.success("적립금 이력 조회 완료", response)
            );
        } catch (IllegalArgumentException e) {
            log.warn("적립금 이력 조회 실패: {}", e.getMessage());

            if (e.getMessage().contains("회원을 찾을 수 없습니다")) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Response.error(e.getMessage(), "E0002"));
            }

            return ResponseEntity.badRequest()
                    .body(Response.error(e.getMessage(), "E0001"));
        }
    }
}
