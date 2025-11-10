package com.payment.api.app.controller.auth;

import com.payment.api.app.common.Response;
import com.payment.api.app.dto.request.auth.LoginRequest;
import com.payment.api.app.dto.request.auth.SignupRequest;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 인증 Controller
 * 회원가입, 로그인, 로그아웃 API를 담당합니다.
 */
@RestController
@RequestMapping("/auth")
@Slf4j
@RequiredArgsConstructor
@Tag(name = "인증 관리", description = "회원 인증 관련 API")
public class AuthController {

    private final MemberService memberService;

    /**
     * 회원가입 API
     */
    @Operation(summary = "회원가입", description = "신규 사용자 회원가입을 처리합니다.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "회원가입 성공",
                    content = @Content(schema = @Schema(implementation = MemberResponse.class))),
            @ApiResponse(responseCode = "400", description = "회원가입 실패 (이메일 중복, 형식 오류 등)")
    })
    @PostMapping("/signup")
    public ResponseEntity<Response<MemberResponse>> signup(
            @Valid @RequestBody SignupRequest request) {
        log.info("회원가입 요청: email={}", request.getEmail());

        try {
            MemberResponse response = memberService.signup(request);
            log.info("회원가입 성공: memberId={}", response.getMemberId());

            return ResponseEntity.ok(Response.success("회원가입이 완료되었습니다.", response));
        } catch (IllegalArgumentException e) {
            log.warn("회원가입 실패: {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(Response.error(e.getMessage(), "E1001"));
        }
    }

    /**
     * 로그인 API
     */
    @Operation(summary = "로그인", description = "회원 인증 및 세션 생성")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "로그인 성공",
                    content = @Content(schema = @Schema(implementation = MemberResponse.class))),
            @ApiResponse(responseCode = "400", description = "로그인 실패 (계정 없음, 비밀번호 불일치 등)")
    })
    @PostMapping("/login")
    public ResponseEntity<Response<MemberResponse>> login(
            @Valid @RequestBody LoginRequest request) {
        log.info("로그인 요청: email={}", request.getEmail());

        try {
            MemberResponse response = memberService.login(request);
            log.info("로그인 성공: memberId={}", response.getMemberId());

            return ResponseEntity.ok(Response.success("로그인되었습니다.", response));
        } catch (IllegalArgumentException e) {
            log.warn("로그인 실패: {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(Response.error(e.getMessage(), "E1005"));
        }
    }

    /**
     * 로그아웃 API
     */
    @Operation(summary = "로그아웃", description = "세션을 종료합니다.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "로그아웃 성공")
    })
    @PostMapping("/logout")
    public ResponseEntity<Response<Void>> logout() {
        log.info("로그아웃 요청");

        memberService.logout();
        log.info("로그아웃 완료");

        return ResponseEntity.ok(Response.success("로그아웃되었습니다.", null));
    }
}
