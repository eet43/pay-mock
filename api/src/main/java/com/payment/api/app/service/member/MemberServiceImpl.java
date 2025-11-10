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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 회원 서비스 구현 클래스
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class MemberServiceImpl implements MemberService {

    private static final long INITIAL_POINT_BALANCE = 100_000_000L; // 초기 적립금 100,000,000원
    private static final String SESSION_MEMBER_ID = "memberId";

    private final MemberMapper memberMapper;
    private final MemberTrxMapper memberTrxMapper;
    private final PointsMapper pointsMapper;
    private final PointsTrxMapper pointsTrxMapper;
    private final PointHistoryTrxMapper pointHistoryTrxMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional(propagation = Propagation.REQUIRED, readOnly = false, rollbackFor = Exception.class)
    public MemberResponse signup(SignupRequest request) {
        log.info("회원가입 시작: email={}", request.getEmail());

        // 1. 이메일 중복 확인
        if (memberMapper.existsByEmail(request.getEmail())) {
            log.warn("중복된 이메일: {}", request.getEmail());
            throw new IllegalArgumentException("이미 가입된 이메일입니다.");
        }

        // 2. 회원 정보 저장
        Member member = Member.builder()
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .name(request.getName())
                .phone(request.getPhone())
                .address(request.getAddress())
                .build();

        memberTrxMapper.insertMember(member);
        log.info("회원 저장 완료: memberId={}", member.getMemberId());

        // 3. 적립금 계정 생성
        Points points = Points.builder()
                .memberId(member.getMemberId())
                .balance(INITIAL_POINT_BALANCE)
                .build();

        pointsTrxMapper.insertPoints(points);
        log.info("적립금 계정 생성: memberId={}, balance={}", member.getMemberId(), INITIAL_POINT_BALANCE);

        // 4. 적립금 이력 기록
        PointHistory pointHistory = PointHistory.builder()
                .memberId(member.getMemberId())
                .amount(INITIAL_POINT_BALANCE)
                .type("EARN")
                .description("회원가입 초기 적립금")
                .build();

        pointHistoryTrxMapper.insertPointHistory(pointHistory);
        log.info("적립금 이력 기록: memberId={}, amount={}", member.getMemberId(), INITIAL_POINT_BALANCE);

        // 5. 응답 생성
        return MemberResponse.builder()
                .memberId(member.getMemberId())
                .email(member.getEmail())
                .name(member.getName())
                .pointBalance(INITIAL_POINT_BALANCE)
                .build();
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, readOnly = true)
    public MemberResponse login(LoginRequest request) {
        log.info("로그인 시작: email={}", request.getEmail());

        // 1. 회원 조회
        Member member = memberMapper.selectByEmail(request.getEmail())
                .orElseThrow(() -> new IllegalArgumentException("회원을 찾을 수 없습니다."));

        // 2. 비밀번호 검증
        if (!passwordEncoder.matches(request.getPassword(), member.getPassword())) {
            log.warn("비밀번호 불일치: email={}", request.getEmail());
            throw new IllegalArgumentException("비밀번호가 올바르지 않습니다.");
        }

        // 3. HttpSession에 회원 정보 저장
        // Redis 세션 저장소가 자동으로 이를 Redis에 저장함
        try {
            var requestAttributes = RequestContextHolder.getRequestAttributes();
            if (requestAttributes instanceof ServletRequestAttributes) {
                HttpSession session = ((ServletRequestAttributes) requestAttributes)
                        .getRequest()
                        .getSession();
                session.setAttribute(SESSION_MEMBER_ID, member.getMemberId());
                session.setAttribute("email", member.getEmail());
                log.info("Redis 세션에 회원 정보 저장: memberId={}", member.getMemberId());
            }
        } catch (Exception e) {
            log.error("세션 저장 실패: {}", e.getMessage());
            throw new IllegalArgumentException("로그인 처리 중 오류가 발생했습니다.");
        }

        // 4. 적립금 조회
        Points points = pointsMapper.selectByMemberId(member.getMemberId())
                .orElseThrow(() -> new IllegalArgumentException("적립금 정보를 찾을 수 없습니다."));

        log.info("로그인 성공: memberId={}, email={}", member.getMemberId(), member.getEmail());

        // 5. 응답 생성
        return MemberResponse.builder()
                .memberId(member.getMemberId())
                .email(member.getEmail())
                .name(member.getName())
                .pointBalance(points.getBalance())
                .build();
    }

    @Override
    public void logout() {
        log.info("로그아웃 시작");

        // HttpSession 무효화 (Redis 세션도 함께 삭제됨)
        try {
            var requestAttributes = RequestContextHolder.getRequestAttributes();
            if (requestAttributes instanceof ServletRequestAttributes) {
                HttpSession session = ((ServletRequestAttributes) requestAttributes)
                        .getRequest()
                        .getSession(false);
                if (session != null) {
                    session.invalidate();
                }
            }
        } catch (Exception e) {
            log.warn("세션 무효화 중 오류: {}", e.getMessage());
        }

        // Spring Security의 SecurityContext 제거
        SecurityContextHolder.clearContext();

        log.info("로그아웃 완료");
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, readOnly = true)
    public MemberResponse getMember() {
        log.info("회원 정보 조회");

        // 1. 세션에서 회원 ID 조회
        Long memberId = getCurrentMemberId();

        // 2. 회원 정보 조회
        Member member = memberMapper.selectById(memberId)
                .orElseThrow(() -> new IllegalArgumentException("회원을 찾을 수 없습니다."));

        // 3. 적립금 조회
        Points points = pointsMapper.selectByMemberId(memberId)
                .orElseThrow(() -> new IllegalArgumentException("적립금 정보를 찾을 수 없습니다."));

        // 4. 응답 생성
        return MemberResponse.builder()
                .memberId(member.getMemberId())
                .email(member.getEmail())
                .name(member.getName())
                .phone(member.getPhone())
                .address(member.getAddress())
                .pointBalance(points.getBalance())
                .build();
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, readOnly = false, rollbackFor = Exception.class)
    public MemberResponse updateMember(MemberRequest request) {
        log.info("회원 정보 수정");

        // 1. 세션에서 회원 ID 조회
        Long memberId = getCurrentMemberId();

        // 2. 회원 정보 조회
        Member member = memberMapper.selectById(memberId)
                .orElseThrow(() -> new IllegalArgumentException("회원을 찾을 수 없습니다."));

        // 3. 회원 정보 수정
        Member updatedMember = Member.builder()
                .memberId(memberId)
                .email(member.getEmail())
                .password(member.getPassword())
                .name(request.getName())
                .phone(request.getPhone())
                .address(request.getAddress())
                .createdAt(member.getCreatedAt())
                .build();

        memberTrxMapper.updateMember(updatedMember);
        log.info("회원 정보 수정 완료: memberId={}", memberId);

        // 4. 적립금 조회
        Points points = pointsMapper.selectByMemberId(memberId)
                .orElseThrow(() -> new IllegalArgumentException("적립금 정보를 찾을 수 없습니다."));

        // 5. 응답 생성
        return MemberResponse.builder()
                .memberId(updatedMember.getMemberId())
                .email(updatedMember.getEmail())
                .name(updatedMember.getName())
                .phone(updatedMember.getPhone())
                .address(updatedMember.getAddress())
                .pointBalance(points.getBalance())
                .build();
    }

    /**
     * 현재 로그인한 회원 ID 조회
     * HttpSession에 저장된 회원 정보를 조회합니다.
     * Redis 세션이 자동으로 이를 유지합니다.
     */
    private Long getCurrentMemberId() {
        try {
            var requestAttributes = RequestContextHolder.getRequestAttributes();
            if (requestAttributes instanceof ServletRequestAttributes) {
                HttpSession session = ((ServletRequestAttributes) requestAttributes)
                        .getRequest()
                        .getSession(false);

                if (session != null) {
                    Long memberId = (Long) session.getAttribute(SESSION_MEMBER_ID);
                    if (memberId != null) {
                        log.debug("세션에서 회원 ID 조회: memberId={}", memberId);
                        return memberId;
                    }
                }
            }
        } catch (Exception e) {
            log.warn("세션 조회 중 오류: {}", e.getMessage());
        }

        log.warn("인증된 회원을 찾을 수 없습니다.");
        throw new IllegalArgumentException("로그인이 필요합니다.");
    }
}
