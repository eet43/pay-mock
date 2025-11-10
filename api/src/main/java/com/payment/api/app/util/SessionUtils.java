package com.payment.api.app.util;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpSession;

/**
 * HTTP 세션에서 회원 정보를 추출하는 유틸리티
 * Redis 기반 Spring Session 사용
 */
@Component
@RequiredArgsConstructor
public class SessionUtils {

    /**
     * 세션에서 memberId 추출
     *
     * @return 회원 ID (세션에 없으면 null)
     */
    public static Long getMemberId() {
        HttpSession session = getSession(false);
        if (session == null) {
            return null;
        }

        Object memberId = session.getAttribute("memberId");
        if (memberId instanceof Long) {
            return (Long) memberId;
        } else if (memberId instanceof Integer) {
            return ((Integer) memberId).longValue();
        }
        return null;
    }

    /**
     * 세션에서 memberId 추출 (필수)
     *
     * @return 회원 ID
     * @throws IllegalArgumentException 세션 또는 memberId가 없을 경우
     */
    public static Long getMemberIdRequired() {
        Long memberId = getMemberId();
        if (memberId == null) {
            throw new IllegalArgumentException("로그인이 필요합니다.");
        }
        return memberId;
    }

    /**
     * 세션에서 email 추출
     *
     * @return 이메일 (세션에 없으면 null)
     */
    public static String getEmail() {
        HttpSession session = getSession(false);
        if (session == null) {
            return null;
        }

        Object email = session.getAttribute("email");
        return email instanceof String ? (String) email : null;
    }

    /**
     * HttpSession 추출
     *
     * @param create true: 세션이 없으면 생성, false: 존재하는 세션만 반환
     * @return HttpSession 또는 null
     */
    private static HttpSession getSession(boolean create) {
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes == null) {
                return null;
            }
            return attributes.getRequest().getSession(create);
        } catch (Exception e) {
            return null;
        }
    }
}
