package com.payment.api.app.service.member;

import com.payment.api.app.dto.request.auth.LoginRequest;
import com.payment.api.app.dto.request.auth.SignupRequest;
import com.payment.api.app.dto.request.member.MemberRequest;
import com.payment.api.app.dto.response.member.MemberResponse;

/**
 * 회원 서비스 인터페이스
 */
public interface MemberService {

    /**
     * 회원가입
     */
    MemberResponse signup(SignupRequest request);

    /**
     * 로그인
     */
    MemberResponse login(LoginRequest request);

    /**
     * 로그아웃
     */
    void logout();

    /**
     * 회원 정보 조회
     */
    MemberResponse getMember();

    /**
     * 회원 정보 수정
     */
    MemberResponse updateMember(MemberRequest request);
}
