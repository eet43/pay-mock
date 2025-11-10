package com.payment.api.app.service.points;

import com.payment.api.app.dto.response.points.PointHistoryListResponse;
import com.payment.api.app.dto.response.points.PointsResponse;
import com.payment.api.app.entity.PointHistory;
import com.payment.api.app.entity.Points;
import com.payment.api.app.repository.points.PointHistoryMapper;
import com.payment.api.app.repository.points.PointHistoryTrxMapper;
import com.payment.api.app.repository.points.PointsMapper;
import com.payment.api.app.repository.points.PointsTrxMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

/**
 * PointsService 단위 테스트
 */
@ExtendWith(MockitoExtension.class)
class PointsServiceTest {

    @Mock
    private PointsMapper pointsMapper;

    @Mock
    private PointsTrxMapper pointsTrxMapper;

    @Mock
    private PointHistoryMapper pointHistoryMapper;

    @Mock
    private PointHistoryTrxMapper pointHistoryTrxMapper;

    @InjectMocks
    private PointsServiceImpl pointsService;

    private Points testPoints;
    private PointHistory testHistory;
    private List<PointHistory> testHistories;

    @BeforeEach
    void setUp() {
        // 테스트 데이터 초기화
        testPoints = Points.builder()
                .pointId(1L)
                .memberId(1L)
                .balance(100000000L)
                .updatedAt(LocalDateTime.now())
                .build();

        testHistory = PointHistory.builder()
                .historyId(1L)
                .memberId(1L)
                .amount(100000000L)
                .type("EARN")
                .description("회원가입 적립금")
                .createdAt(LocalDateTime.now())
                .build();

        // 이력 목록 생성
        testHistories = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            testHistories.add(PointHistory.builder()
                    .historyId((long) i)
                    .memberId(1L)
                    .amount(i == 1 ? 100000000L : -50000L)
                    .type(i == 1 ? "EARN" : "USE")
                    .description(i == 1 ? "회원가입 적립금" : "주문 결제")
                    .createdAt(LocalDateTime.now().minusDays(i))
                    .build());
        }
    }

    /**
     * TC-1: 적립금 초기화
     */
    @Test
    void testInitializePointsSuccess() {
        // Given
        Long memberId = 1L;
        Long initialAmount = 100000000L;

        // When
        pointsService.initializePoints(memberId, initialAmount);

        // Then
        verify(pointsTrxMapper, times(1)).insertPoints(any(Points.class));
        verify(pointHistoryTrxMapper, times(1)).insertPointHistory(any(PointHistory.class));
    }

    /**
     * TC-2: 적립금 잔액 조회
     */
    @Test
    void testGetBalanceSuccess() {
        // Given
        Long memberId = 1L;
        when(pointsMapper.selectByMemberId(memberId)).thenReturn(Optional.of(testPoints));

        // When
        PointsResponse response = pointsService.getBalance(memberId);

        // Then
        assertNotNull(response);
        assertEquals(100000000L, response.getBalance());
        assertEquals(memberId, response.getMemberId());
        verify(pointsMapper, times(1)).selectByMemberId(memberId);
    }

    /**
     * TC-3: 적립금 잔액 조회 실패 - 회원 없음
     */
    @Test
    void testGetBalanceFail_MemberNotFound() {
        // Given
        Long memberId = 999L;
        when(pointsMapper.selectByMemberId(memberId)).thenReturn(Optional.empty());

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> {
            pointsService.getBalance(memberId);
        });
        verify(pointsMapper, times(1)).selectByMemberId(memberId);
    }

    /**
     * TC-4: 사용 가능 적립금 조회
     */
    @Test
    void testGetAvailableAmountSuccess() {
        // Given
        Long memberId = 1L;
        when(pointsMapper.selectByMemberId(memberId)).thenReturn(Optional.of(testPoints));

        // When
        Long availableAmount = pointsService.getAvailableAmount(memberId);

        // Then
        assertEquals(100000000L, availableAmount);
        verify(pointsMapper, times(1)).selectByMemberId(memberId);
    }

    /**
     * TC-5: 적립금 정상 차감
     */
    @Test
    void testDeductPointsSuccess() {
        // Given
        Long memberId = 1L;
        Long deductAmount = 50000L;
        String description = "주문 결제";

        when(pointsMapper.selectByMemberId(memberId)).thenReturn(Optional.of(testPoints));

        // When
        pointsService.deductPoints(memberId, deductAmount, description);

        // Then
        verify(pointsMapper, times(1)).selectByMemberId(memberId);
        verify(pointsTrxMapper, times(1)).updatePoints(any(Points.class));
        verify(pointHistoryTrxMapper, times(1)).insertPointHistory(any(PointHistory.class));
    }

    /**
     * TC-6: 적립금 차감 실패 - 잔액 부족
     */
    @Test
    void testDeductPointsFail_InsufficientBalance() {
        // Given
        Long memberId = 1L;
        Long deductAmount = 200000000L; // 잔액보다 많음
        String description = "주문 결제";

        Points lowPoints = Points.builder()
                .pointId(1L)
                .memberId(1L)
                .balance(100000L)
                .build();

        when(pointsMapper.selectByMemberId(memberId)).thenReturn(Optional.of(lowPoints));

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> {
            pointsService.deductPoints(memberId, deductAmount, description);
        });
        verify(pointsTrxMapper, never()).updatePoints(any());
    }

    /**
     * TC-7: 적립금 차감 실패 - 100원 단위 아님
     */
    @Test
    void testDeductPointsFail_InvalidUnit() {
        // Given
        Long memberId = 1L;
        Long deductAmount = 50L; // 100원 단위가 아님
        String description = "주문 결제";

        when(pointsMapper.selectByMemberId(memberId)).thenReturn(Optional.of(testPoints));

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> {
            pointsService.deductPoints(memberId, deductAmount, description);
        });
        verify(pointsTrxMapper, never()).updatePoints(any());
    }

    /**
     * TC-8: 적립금 차감 실패 - 최소 금액 미만
     */
    @Test
    void testDeductPointsFail_MinimumAmount() {
        // Given
        Long memberId = 1L;
        Long deductAmount = 50L; // 최소 100원 미만
        String description = "주문 결제";

        when(pointsMapper.selectByMemberId(memberId)).thenReturn(Optional.of(testPoints));

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> {
            pointsService.deductPoints(memberId, deductAmount, description);
        });
    }

    /**
     * TC-9: 적립금 정상 환불
     */
    @Test
    void testRefundPointsSuccess() {
        // Given
        Long memberId = 1L;
        Long refundAmount = 50000L;
        String description = "주문 취소";

        when(pointsMapper.selectByMemberId(memberId)).thenReturn(Optional.of(testPoints));

        // When
        pointsService.refundPoints(memberId, refundAmount, description);

        // Then
        verify(pointsMapper, times(1)).selectByMemberId(memberId);
        verify(pointsTrxMapper, times(1)).updatePoints(any(Points.class));
        verify(pointHistoryTrxMapper, times(1)).insertPointHistory(any(PointHistory.class));
    }

    /**
     * TC-10: 적립금 환불 실패 - 100원 단위 아님
     */
    @Test
    void testRefundPointsFail_InvalidUnit() {
        // Given
        Long memberId = 1L;
        Long refundAmount = 50L; // 100원 단위가 아님
        String description = "주문 취소";

        when(pointsMapper.selectByMemberId(memberId)).thenReturn(Optional.of(testPoints));

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> {
            pointsService.refundPoints(memberId, refundAmount, description);
        });
        verify(pointsTrxMapper, never()).updatePoints(any());
    }

    /**
     * TC-11: 적립금 이력 조회 (페이징)
     */
    @Test
    void testGetHistorySuccess_WithPaging() {
        // Given
        Long memberId = 1L;
        int page = 0;
        int size = 20;
        String type = "ALL";

        when(pointHistoryMapper.selectByMemberIdWithPaging(memberId, 0, 20, type))
                .thenReturn(testHistories);
        when(pointHistoryMapper.countByMemberId(memberId, type))
                .thenReturn(5L);

        // When
        PointHistoryListResponse response = pointsService.getHistory(memberId, page, size, type);

        // Then
        assertNotNull(response);
        assertEquals(5, response.getHistories().size());
        assertEquals(5L, response.getTotalCount());
        assertEquals(0, response.getPage());
        assertEquals(20, response.getSize());
        assertEquals(1, response.getTotalPages());
        verify(pointHistoryMapper, times(1)).selectByMemberIdWithPaging(memberId, 0, 20, type);
    }

    /**
     * TC-12: 적립금 이력 조회 (유형 필터)
     */
    @Test
    void testGetHistorySuccess_WithTypeFilter() {
        // Given
        Long memberId = 1L;
        int page = 0;
        int size = 20;
        String type = "USE";

        List<PointHistory> useHistories = testHistories.stream()
                .filter(h -> "USE".equals(h.getType()))
                .toList();

        when(pointHistoryMapper.selectByMemberIdWithPaging(memberId, 0, 20, type))
                .thenReturn(new ArrayList<>(useHistories));
        when(pointHistoryMapper.countByMemberId(memberId, type))
                .thenReturn((long) useHistories.size());

        // When
        PointHistoryListResponse response = pointsService.getHistory(memberId, page, size, type);

        // Then
        assertNotNull(response);
        assertEquals(4, response.getHistories().size());
        verify(pointHistoryMapper, times(1)).selectByMemberIdWithPaging(memberId, 0, 20, type);
    }

    /**
     * TC-13: 적립금 이력 조회 실패 - 유효하지 않은 페이지
     */
    @Test
    void testGetHistoryFail_InvalidPage() {
        // Given
        Long memberId = 1L;
        int page = -1;
        int size = 20;
        String type = "ALL";

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> {
            pointsService.getHistory(memberId, page, size, type);
        });
        verify(pointHistoryMapper, never()).selectByMemberIdWithPaging(anyLong(), anyInt(), anyInt(), anyString());
    }

    /**
     * TC-14: 적립금 이력 조회 실패 - 유효하지 않은 타입
     */
    @Test
    void testGetHistoryFail_InvalidType() {
        // Given
        Long memberId = 1L;
        int page = 0;
        int size = 20;
        String type = "INVALID";

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> {
            pointsService.getHistory(memberId, page, size, type);
        });
        verify(pointHistoryMapper, never()).selectByMemberIdWithPaging(anyLong(), anyInt(), anyInt(), anyString());
    }
}
