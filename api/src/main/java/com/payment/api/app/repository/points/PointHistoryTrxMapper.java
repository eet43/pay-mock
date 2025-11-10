package com.payment.api.app.repository.points;

import com.payment.api.app.entity.PointHistory;
import org.apache.ibatis.annotations.Mapper;

/**
 * PointHistory 등록/수정/삭제 Mapper (Read/Write)
 */
@Mapper
public interface PointHistoryTrxMapper {

    /**
     * 적립금 이력 등록
     */
    int insertPointHistory(PointHistory pointHistory);
}
