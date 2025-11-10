package com.payment.api.app.repository.points;

import com.payment.api.app.entity.PointHistory;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * PointHistory 조회 Mapper (ReadOnly)
 */
@Mapper
public interface PointHistoryMapper {

    /**
     * 회원 ID로 적립금 이력 조회
     */
    List<PointHistory> selectByMemberId(Long memberId);

    /**
     * 회원 ID로 적립금 이력 조회 (페이징 + 필터)
     * @param memberId 회원 ID
     * @param offset 시작 위치
     * @param limit 조회 개수
     * @param type 이력 유형 (ALL, EARN, USE, REFUND)
     */
    List<PointHistory> selectByMemberIdWithPaging(Long memberId, int offset, int limit, String type);

    /**
     * 회원의 적립금 이력 개수 조회 (필터)
     * @param memberId 회원 ID
     * @param type 이력 유형 (ALL, EARN, USE, REFUND)
     */
    Long countByMemberId(Long memberId, String type);
}
