package com.payment.api.app.repository.points;

import com.payment.api.app.entity.Points;
import org.apache.ibatis.annotations.Mapper;

/**
 * Points 등록/수정/삭제 Mapper (Read/Write)
 */
@Mapper
public interface PointsTrxMapper {

    /**
     * 적립금 등록
     */
    int insertPoints(Points points);

    /**
     * 적립금 수정
     */
    int updatePoints(Points points);
}
