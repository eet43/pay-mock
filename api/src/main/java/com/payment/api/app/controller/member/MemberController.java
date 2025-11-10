package com.payment.api.app.controller.member;

import com.payment.api.app.common.Response;
import com.payment.api.app.dto.request.member.MemberRequest;
import com.payment.api.app.dto.response.member.MemberResponse;
import com.payment.api.app.service.member.MemberService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 회원 정보 Controller
 * 회원 정보 조회 및 수정 API를 담당합니다.
 */
@RestController
@RequestMapping("/members")
@Slf4j
@RequiredArgsConstructor
@Tag(name = "회원 정보 관리", description = "회원 정보 조회 및 수정 API")
public class MemberController {

    private final MemberService memberService;

    /**
     * 회원 정보 조회 API
     */
    @Operation(summary = "회원 정보 조회", description = "현재 로그인한 사용자의 회원 정보를 조회합니다.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "조회 성공",
                    content = @Content(schema = @Schema(implementation = MemberResponse.class))),
            @ApiResponse(responseCode = "401", description = "로그인 필요"),
            @ApiResponse(responseCode = "404", description = "회원 정보를 찾을 수 없음")
    })
    @GetMapping
    public ResponseEntity<Response<MemberResponse>> getMember() {
        log.debug("회원 정보 조회 요청");

        try {
            MemberResponse response = memberService.getMember();
            log.debug("회원 정보 조회 성공: memberId={}", response.getMemberId());

            return ResponseEntity.ok(Response.success("회원 정보 조회 완료", response));
        } catch (IllegalArgumentException e) {
            log.warn("회원 정보 조회 실패: {}", e.getMessage());

            // 로그인이 필요한 경우
            if (e.getMessage().contains("로그인")) {
                return ResponseEntity.status(401)
                        .body(Response.error(e.getMessage(), "E2000"));
            }

            return ResponseEntity.status(404)
                    .body(Response.error(e.getMessage(), "E2001"));
        }
    }

    /**
     * 회원 정보 수정 API
     */
    @Operation(summary = "회원 정보 수정", description = "회원 정보를 수정합니다.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "수정 성공",
                    content = @Content(schema = @Schema(implementation = MemberResponse.class))),
            @ApiResponse(responseCode = "400", description = "수정 실패 (유효하지 않은 입력 등)"),
            @ApiResponse(responseCode = "401", description = "로그인 필요"),
            @ApiResponse(responseCode = "404", description = "회원 정보를 찾을 수 없음")
    })
    @PutMapping
    public ResponseEntity<Response<MemberResponse>> updateMember(
            @Valid @RequestBody MemberRequest request) {
        log.debug("회원 정보 수정 요청: name={}", request.getName());

        try {
            MemberResponse response = memberService.updateMember(request);
            log.debug("회원 정보 수정 성공: memberId={}", response.getMemberId());

            return ResponseEntity.ok(Response.success("회원 정보 수정 완료", response));
        } catch (IllegalArgumentException e) {
            log.warn("회원 정보 수정 실패: {}", e.getMessage());

            // 로그인이 필요한 경우
            if (e.getMessage().contains("로그인")) {
                return ResponseEntity.status(401)
                        .body(Response.error(e.getMessage(), "E2000"));
            }

            return ResponseEntity.badRequest()
                    .body(Response.error(e.getMessage(), "E2002"));
        }
    }
}
