package com.payment.api.app.service.points;

import com.payment.api.app.dto.response.points.PointHistoryListResponse;
import com.payment.api.app.dto.response.points.PointHistoryResponse;
import com.payment.api.app.dto.response.points.PointsResponse;
import com.payment.api.app.entity.PointHistory;
import com.payment.api.app.entity.Points;
import com.payment.api.app.repository.points.PointHistoryMapper;
import com.payment.api.app.repository.points.PointHistoryTrxMapper;
import com.payment.api.app.repository.points.PointsMapper;
import com.payment.api.app.repository.points.PointsTrxMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 적립금 서비스 구현
 * 적립금 관리 관련 비즈니스 로직 구현
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class PointsServiceImpl implements PointsService {

    private final PointsMapper pointsMapper;
    private final PointsTrxMapper pointsTrxMapper;
    private final PointHistoryMapper pointHistoryMapper;
    private final PointHistoryTrxMapper pointHistoryTrxMapper;

    /**
     * 페이징 설정 상수
     */
    private static final int MAX_PAGE_SIZE = 100;

    /**
     * 적립금 차감/사용 시 검증 상수
     */
    private static final long MIN_DEDUCT_AMOUNT = 100L; // 최소 100원
    private static final long DEDUCT_UNIT = 100L; // 100원 단위

    @Override
    @Transactional
    public void initializePoints(Long memberId, Long initialAmount) {
        if (memberId == null || memberId <= 0) {
            throw new IllegalArgumentException("유효하지 않은 회원 ID입니다.");
        }

        if (initialAmount == null || initialAmount < 0) {
            throw new IllegalArgumentException("유효하지 않은 초기 적립금입니다.");
        }

        // Points 엔티티 생성 및 저장
        Points points = Points.builder()
                .memberId(memberId)
                .balance(initialAmount)
                .build();

        pointsTrxMapper.insertPoints(points);

        // PointHistory 기록 (EARN)
        PointHistory history = PointHistory.builder()
                .memberId(memberId)
                .amount(initialAmount)
                .type("EARN")
                .description("회원가입 적립금")
                .build();

        pointHistoryTrxMapper.insertPointHistory(history);

        log.info("적립금 초기화 완료: memberId={}, initialAmount={}", memberId, initialAmount);
    }

    @Override
    public PointsResponse getBalance(Long memberId) {
        if (memberId == null || memberId <= 0) {
            throw new IllegalArgumentException("유효하지 않은 회원 ID입니다.");
        }

        // 적립금 조회
        Points points = pointsMapper.selectByMemberId(memberId)
                .orElseThrow(() -> {
                    log.warn("적립금 정보를 찾을 수 없습니다: memberId={}", memberId);
                    return new IllegalArgumentException("회원을 찾을 수 없습니다.");
                });

        log.debug("적립금 잔액 조회 완료: memberId={}, balance={}", memberId, points.getBalance());

        // 응답 반환
        return PointsResponse.builder()
                .memberId(points.getMemberId())
                .balance(points.getBalance())
                .updatedAt(points.getUpdatedAt())
                .build();
    }

    @Override
    public Long getAvailableAmount(Long memberId) {
        if (memberId == null || memberId <= 0) {
            throw new IllegalArgumentException("유효하지 않은 회원 ID입니다.");
        }

        // 적립금 조회
        Points points = pointsMapper.selectByMemberId(memberId)
                .orElseThrow(() -> new IllegalArgumentException("회원을 찾을 수 없습니다."));

        log.debug("사용 가능 적립금 조회: memberId={}, availableAmount={}", memberId, points.getBalance());

        return points.getBalance();
    }

    @Override
    @Transactional
    public void deductPoints(Long memberId, Long amount, String description) {
        if (memberId == null || memberId <= 0) {
            throw new IllegalArgumentException("유효하지 않은 회원 ID입니다.");
        }

        // 적립금 차감 금액 유효성 검증
        validateDeductAmount(amount);

        // 현재 적립금 조회
        Points points = pointsMapper.selectByMemberId(memberId)
                .orElseThrow(() -> new IllegalArgumentException("회원을 찾을 수 없습니다."));

        // 잔액 확인
        if (points.getBalance() < amount) {
            log.warn("보유 적립금 부족: memberId={}, balance={}, requestAmount={}",
                    memberId, points.getBalance(), amount);
            throw new IllegalArgumentException("보유 적립금을 초과할 수 없습니다.");
        }

        // 적립금 차감
        Long newBalance = points.getBalance() - amount;
        Points updatedPoints = Points.builder()
                .memberId(memberId)
                .balance(newBalance)
                .build();

        pointsTrxMapper.updatePoints(updatedPoints);

        // PointHistory 기록 (USE)
        PointHistory history = PointHistory.builder()
                .memberId(memberId)
                .amount(-amount) // 차감은 음수로 기록
                .type("USE")
                .description(description)
                .build();

        pointHistoryTrxMapper.insertPointHistory(history);

        log.info("적립금 차감 완료: memberId={}, deductAmount={}, newBalance={}, description={}",
                memberId, amount, newBalance, description);
    }

    @Override
    @Transactional
    public void refundPoints(Long memberId, Long amount, String description) {
        if (memberId == null || memberId <= 0) {
            throw new IllegalArgumentException("유효하지 않은 회원 ID입니다.");
        }

        // 환불 금액 유효성 검증
        if (amount == null || amount <= 0) {
            throw new IllegalArgumentException("유효하지 않은 환불 금액입니다.");
        }

        if (amount % DEDUCT_UNIT != 0) {
            throw new IllegalArgumentException("100원 단위로만 환불 가능합니다.");
        }

        // 현재 적립금 조회
        Points points = pointsMapper.selectByMemberId(memberId)
                .orElseThrow(() -> new IllegalArgumentException("회원을 찾을 수 없습니다."));

        // 적립금 증가
        Long newBalance = points.getBalance() + amount;
        Points updatedPoints = Points.builder()
                .memberId(memberId)
                .balance(newBalance)
                .build();

        pointsTrxMapper.updatePoints(updatedPoints);

        // PointHistory 기록 (REFUND)
        PointHistory history = PointHistory.builder()
                .memberId(memberId)
                .amount(amount)
                .type("REFUND")
                .description(description)
                .build();

        pointHistoryTrxMapper.insertPointHistory(history);

        log.info("적립금 환불 완료: memberId={}, refundAmount={}, newBalance={}, description={}",
                memberId, amount, newBalance, description);
    }

    @Override
    public PointHistoryListResponse getHistory(Long memberId, int page, int size, String type) {
        if (memberId == null || memberId <= 0) {
            throw new IllegalArgumentException("유효하지 않은 회원 ID입니다.");
        }

        // 페이지 유효성 검증
        validatePagination(page, size);

        // 유형 검증
        validateType(type);

        // offset 계산 (0-based)
        int offset = page * size;

        // 적립금 이력 조회
        List<PointHistory> histories = pointHistoryMapper.selectByMemberIdWithPaging(memberId, offset, size, type);
        List<PointHistoryResponse> historyResponses = histories.stream()
                .map(this::convertToHistoryResponse)
                .toList();

        // 전체 이력 개수 조회
        Long totalCount = pointHistoryMapper.countByMemberId(memberId, type);

        // 전체 페이지 수 계산
        Integer totalPages = (int) Math.ceil((double) totalCount / size);

        log.debug("적립금 이력 조회 완료: memberId={}, page={}, size={}, type={}, totalCount={}, totalPages={}",
                memberId, page, size, type, totalCount, totalPages);

        // 응답 반환
        return PointHistoryListResponse.builder()
                .histories(historyResponses)
                .totalCount(totalCount)
                .page(page)
                .size(size)
                .totalPages(totalPages)
                .build();
    }

    /**
     * 적립금 차감 금액 유효성 검증
     *
     * @param amount 차감할 금액
     * @throws IllegalArgumentException 유효하지 않은 금액
     */
    private void validateDeductAmount(Long amount) {
        if (amount == null || amount <= 0) {
            throw new IllegalArgumentException("유효하지 않은 차감 금액입니다.");
        }

        if (amount < MIN_DEDUCT_AMOUNT) {
            throw new IllegalArgumentException("최소 100원 이상 사용 가능합니다.");
        }

        if (amount % DEDUCT_UNIT != 0) {
            throw new IllegalArgumentException("100원 단위로만 사용 가능합니다.");
        }
    }

    /**
     * 페이징 파라미터 유효성 검증
     *
     * @param page 페이지 번호
     * @param size 페이지 크기
     * @throws IllegalArgumentException 유효하지 않은 파라미터
     */
    private void validatePagination(int page, int size) {
        if (page < 0) {
            throw new IllegalArgumentException("유효하지 않은 페이지 번호입니다.");
        }

        if (size <= 0 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("유효하지 않은 페이지 크기입니다.");
        }
    }

    /**
     * 이력 유형 유효성 검증
     *
     * @param type 이력 유형
     * @throws IllegalArgumentException 유효하지 않은 유형
     */
    private void validateType(String type) {
        if (type == null || type.trim().isEmpty()) {
            throw new IllegalArgumentException("유효하지 않은 이력 유형입니다.");
        }

        String upperType = type.toUpperCase();
        if (!upperType.equals("ALL") && !upperType.equals("EARN") &&
            !upperType.equals("USE") && !upperType.equals("REFUND")) {
            throw new IllegalArgumentException("유효하지 않은 이력 유형입니다.");
        }
    }

    /**
     * PointHistory Entity를 PointHistoryResponse DTO로 변환
     *
     * @param history PointHistory 엔티티
     * @return PointHistoryResponse DTO
     */
    private PointHistoryResponse convertToHistoryResponse(PointHistory history) {
        return PointHistoryResponse.builder()
                .historyId(history.getHistoryId())
                .memberId(history.getMemberId())
                .amount(history.getAmount())
                .type(history.getType())
                .description(history.getDescription())
                .createdAt(history.getCreatedAt())
                .build();
    }
}
