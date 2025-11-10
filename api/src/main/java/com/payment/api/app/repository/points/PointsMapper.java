package com.payment.api.app.repository.points;

import com.payment.api.app.entity.Points;
import org.apache.ibatis.annotations.Mapper;

import java.util.Optional;

/**
 * Points 조회 Mapper (ReadOnly)
 */
@Mapper
public interface PointsMapper {

    /**
     * 회원 ID로 적립금 조회
     */
    Optional<Points> selectByMemberId(Long memberId);
}
