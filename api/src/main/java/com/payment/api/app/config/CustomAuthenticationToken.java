package com.payment.api.app.config;

import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.io.Serializable;
import java.util.Collections;

/**
 * Custom Authentication Token
 * 세션 기반 인증을 위한 커스텀 토큰입니다.
 * Serializable을 구현하여 HttpSession에 저장/복원 가능하게 합니다.
 */
public class CustomAuthenticationToken extends AbstractAuthenticationToken implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Long memberId;
    private final String email;

    public CustomAuthenticationToken(Long memberId, String email) {
        super(Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER")));
        this.memberId = memberId;
        this.email = email;
        setAuthenticated(true);
    }

    @Override
    public Object getCredentials() {
        return null;
    }

    @Override
    public Object getPrincipal() {
        return memberId;
    }

    public Long getMemberId() {
        return memberId;
    }

    public String getEmail() {
        return email;
    }
}
