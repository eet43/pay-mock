package com.payment.api.app.service.member;

import com.payment.api.app.dto.request.auth.LoginRequest;
import com.payment.api.app.dto.request.auth.SignupRequest;
import com.payment.api.app.dto.request.member.MemberRequest;
import com.payment.api.app.dto.response.member.MemberResponse;
import com.payment.api.app.entity.Member;
import com.payment.api.app.entity.PointHistory;
import com.payment.api.app.entity.Points;
import com.payment.api.app.repository.member.MemberMapper;
import com.payment.api.app.repository.member.MemberTrxMapper;
import com.payment.api.app.repository.points.PointHistoryTrxMapper;
import com.payment.api.app.repository.points.PointsMapper;
import com.payment.api.app.repository.points.PointsTrxMapper;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * MemberService 단위 테스트
 */
@ExtendWith(MockitoExtension.class)
class MemberServiceTest {

    @Mock
    private MemberMapper memberMapper;

    @Mock
    private MemberTrxMapper memberTrxMapper;

    @Mock
    private PointsMapper pointsMapper;

    @Mock
    private PointsTrxMapper pointsTrxMapper;

    @Mock
    private PointHistoryTrxMapper pointHistoryTrxMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private HttpSession httpSession;

    @InjectMocks
    private MemberServiceImpl memberService;

    private SignupRequest signupRequest;
    private LoginRequest loginRequest;
    private Member testMember;
    private Points testPoints;

    @BeforeEach
    void setUp() {
        // Test data 초기화
        signupRequest = SignupRequest.builder()
                .email("test@example.com")
                .password("password123!")
                .name("테스트사용자")
                .phone("010-1234-5678")
                .address("서울시 강남구")
                .build();

        loginRequest = LoginRequest.builder()
                .email("test@example.com")
                .password("password123!")
                .build();

        testMember = Member.builder()
                .memberId(1L)
                .email("test@example.com")
                .password("$2a$10$encrypted")
                .name("테스트사용자")
                .phone("010-1234-5678")
                .address("서울시 강남구")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        testPoints = Points.builder()
                .pointId(1L)
                .memberId(1L)
                .balance(100_000_000L)
                .updatedAt(LocalDateTime.now())
                .build();
    }

    /**
     * TC-1: 정상 회원가입 테스트
     */
    @Test
    void testSignupSuccess() {
        // Given
        when(memberMapper.existsByEmail(signupRequest.getEmail())).thenReturn(false);
        when(passwordEncoder.encode(signupRequest.getPassword())).thenReturn("$2a$10$encrypted");

        // insertMember 후 memberId 설정 (ReflectionTestUtils 사용)
        doAnswer(invocation -> {
            Member member = invocation.getArgument(0);
            ReflectionTestUtils.setField(member, "memberId", 1L);
            return null;
        }).when(memberTrxMapper).insertMember(any(Member.class));

        // Void 메서드는 doNothing().when() 체이닝으로 매번 same behavior 보장
        doNothing()
                .doNothing()
                .when(pointsTrxMapper).insertPoints(any(Points.class));

        doNothing()
                .doNothing()
                .when(pointHistoryTrxMapper).insertPointHistory(any(PointHistory.class));

        // When
        MemberResponse response = memberService.signup(signupRequest);

        // Then
        assertNotNull(response);
        assertEquals(1L, response.getMemberId());
        assertEquals("test@example.com", response.getEmail());
        assertEquals("테스트사용자", response.getName());
        assertEquals(100_000_000L, response.getPointBalance());

        // Verify
        verify(memberMapper, times(1)).existsByEmail(signupRequest.getEmail());
        verify(memberTrxMapper, times(1)).insertMember(any(Member.class));
        verify(pointsTrxMapper, times(1)).insertPoints(any(Points.class));
        verify(pointHistoryTrxMapper, times(1)).insertPointHistory(any(PointHistory.class));
    }

    /**
     * TC-2: 이메일 중복 회원가입 테스트
     */
    @Test
    void testSignupDuplicateEmail() {
        // Given
        when(memberMapper.existsByEmail(signupRequest.getEmail())).thenReturn(true);

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> memberService.signup(signupRequest));

        // Verify
        verify(memberMapper, times(1)).existsByEmail(signupRequest.getEmail());
        verify(memberTrxMapper, never()).insertMember(any());
    }

    /**
     * TC-3: 정상 로그인 테스트
     */
    @Test
    void testLoginSuccess() {
        // Given
        when(memberMapper.selectByEmail(loginRequest.getEmail()))
                .thenReturn(Optional.of(testMember));
        when(passwordEncoder.matches(loginRequest.getPassword(), testMember.getPassword()))
                .thenReturn(true);
        when(pointsMapper.selectByMemberId(testMember.getMemberId()))
                .thenReturn(Optional.of(testPoints));

        // Mock RequestContextHolder
        ServletRequestAttributes attributes = mock(ServletRequestAttributes.class);
        RequestContextHolder.setRequestAttributes(attributes);
        jakarta.servlet.http.HttpServletRequest mockRequest = mock(jakarta.servlet.http.HttpServletRequest.class);
        when(attributes.getRequest()).thenReturn(mockRequest);
        when(mockRequest.getSession()).thenReturn(httpSession);

        // When
        MemberResponse response = memberService.login(loginRequest);

        // Then
        assertNotNull(response);
        assertEquals(1L, response.getMemberId());
        assertEquals("test@example.com", response.getEmail());
        assertEquals("테스트사용자", response.getName());
        assertEquals(100_000_000L, response.getPointBalance());

        // Verify
        verify(memberMapper, times(1)).selectByEmail(loginRequest.getEmail());
        verify(passwordEncoder, times(1)).matches(loginRequest.getPassword(), testMember.getPassword());
        verify(httpSession, times(1)).setAttribute("memberId", 1L);
    }

    /**
     * TC-4: 회원을 찾을 수 없음 로그인 테스트
     */
    @Test
    void testLoginMemberNotFound() {
        // Given
        when(memberMapper.selectByEmail(loginRequest.getEmail()))
                .thenReturn(Optional.empty());

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> memberService.login(loginRequest));

        // Verify
        verify(memberMapper, times(1)).selectByEmail(loginRequest.getEmail());
        verify(passwordEncoder, never()).matches(any(), any());
    }

    /**
     * TC-5: 비밀번호 불일치 로그인 테스트
     */
    @Test
    void testLoginPasswordMismatch() {
        // Given
        when(memberMapper.selectByEmail(loginRequest.getEmail()))
                .thenReturn(Optional.of(testMember));
        when(passwordEncoder.matches(loginRequest.getPassword(), testMember.getPassword()))
                .thenReturn(false);

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> memberService.login(loginRequest));

        // Verify
        verify(memberMapper, times(1)).selectByEmail(loginRequest.getEmail());
        verify(passwordEncoder, times(1)).matches(loginRequest.getPassword(), testMember.getPassword());
    }

    /**
     * TC-6: 회원정보 수정 테스트
     */
    @Test
    void testUpdateMemberSuccess() {
        // Given
        MemberRequest updateRequest = MemberRequest.builder()
                .name("수정된이름")
                .phone("010-9876-5432")
                .address("서울시 서초구")
                .build();

        ServletRequestAttributes attributes = mock(ServletRequestAttributes.class);
        RequestContextHolder.setRequestAttributes(attributes);
        jakarta.servlet.http.HttpServletRequest mockRequest = mock(jakarta.servlet.http.HttpServletRequest.class);
        when(attributes.getRequest()).thenReturn(mockRequest);
        when(mockRequest.getSession(false)).thenReturn(httpSession);
        when(httpSession.getAttribute("memberId")).thenReturn(1L);

        when(memberMapper.selectById(1L)).thenReturn(Optional.of(testMember));
        when(pointsMapper.selectByMemberId(1L)).thenReturn(Optional.of(testPoints));

        // When
        MemberResponse response = memberService.updateMember(updateRequest);

        // Then
        assertNotNull(response);
        assertEquals(1L, response.getMemberId());
        assertEquals("수정된이름", response.getName());
        assertEquals("010-9876-5432", response.getPhone());
        assertEquals("서울시 서초구", response.getAddress());

        // Verify
        verify(memberTrxMapper, times(1)).updateMember(any(Member.class));
    }

    /**
     * TC-7: 세션 없을 때 회원정보 수정 실패
     */
    @Test
    void testUpdateMemberSessionNotFound() {
        // Given
        MemberRequest updateRequest = MemberRequest.builder()
                .name("수정된이름")
                .phone("010-9876-5432")
                .address("서울시 서초구")
                .build();

        ServletRequestAttributes attributes = mock(ServletRequestAttributes.class);
        RequestContextHolder.setRequestAttributes(attributes);
        jakarta.servlet.http.HttpServletRequest mockRequest = mock(jakarta.servlet.http.HttpServletRequest.class);
        when(attributes.getRequest()).thenReturn(mockRequest);
        when(mockRequest.getSession(false)).thenReturn(null);

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> memberService.updateMember(updateRequest));
    }

    /**
     * TC-8: 정상 로그아웃 테스트
     */
    @Test
    void testLogoutSuccess() {
        // Given
        ServletRequestAttributes attributes = mock(ServletRequestAttributes.class);
        RequestContextHolder.setRequestAttributes(attributes);
        jakarta.servlet.http.HttpServletRequest mockRequest = mock(jakarta.servlet.http.HttpServletRequest.class);
        when(attributes.getRequest()).thenReturn(mockRequest);
        when(mockRequest.getSession(false)).thenReturn(httpSession);

        // When
        memberService.logout();

        // Then
        verify(httpSession, times(1)).invalidate();
    }

    /**
     * TC-9: 세션 없을 때 로그아웃 테스트
     */
    @Test
    void testLogoutNoSession() {
        // Given
        ServletRequestAttributes attributes = mock(ServletRequestAttributes.class);
        RequestContextHolder.setRequestAttributes(attributes);
        jakarta.servlet.http.HttpServletRequest mockRequest = mock(jakarta.servlet.http.HttpServletRequest.class);
        when(attributes.getRequest()).thenReturn(mockRequest);
        when(mockRequest.getSession(false)).thenReturn(null);

        // When & Then (예외 발생 안 함, 조용히 처리)
        assertDoesNotThrow(() -> memberService.logout());
    }

    /**
     * TC-10: 회원정보 조회 테스트
     */
    @Test
    void testGetMemberSuccess() {
        // Given
        ServletRequestAttributes attributes = mock(ServletRequestAttributes.class);
        RequestContextHolder.setRequestAttributes(attributes);
        jakarta.servlet.http.HttpServletRequest mockRequest = mock(jakarta.servlet.http.HttpServletRequest.class);
        when(attributes.getRequest()).thenReturn(mockRequest);
        when(mockRequest.getSession(false)).thenReturn(httpSession);
        when(httpSession.getAttribute("memberId")).thenReturn(1L);

        when(memberMapper.selectById(1L)).thenReturn(Optional.of(testMember));
        when(pointsMapper.selectByMemberId(1L)).thenReturn(Optional.of(testPoints));

        // When
        MemberResponse response = memberService.getMember();

        // Then
        assertNotNull(response);
        assertEquals(1L, response.getMemberId());
        assertEquals("test@example.com", response.getEmail());
        assertEquals("테스트사용자", response.getName());
        assertEquals(100_000_000L, response.getPointBalance());

        // Verify
        verify(memberMapper, times(1)).selectById(1L);
        verify(pointsMapper, times(1)).selectByMemberId(1L);
    }

    /**
     * TC-11: 세션 없을 때 회원정보 조회 실패
     */
    @Test
    void testGetMemberNoSession() {
        // Given
        ServletRequestAttributes attributes = mock(ServletRequestAttributes.class);
        RequestContextHolder.setRequestAttributes(attributes);
        jakarta.servlet.http.HttpServletRequest mockRequest = mock(jakarta.servlet.http.HttpServletRequest.class);
        when(attributes.getRequest()).thenReturn(mockRequest);
        when(mockRequest.getSession(false)).thenReturn(null);

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> memberService.getMember());
    }
}
