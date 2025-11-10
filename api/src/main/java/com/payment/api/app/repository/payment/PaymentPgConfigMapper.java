package com.payment.api.app.repository.payment;

import com.payment.api.app.entity.PaymentPgConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

/**
 * PG 설정 Mapper
 * - 이니시스, 토스페이 등 PG사 설정 관리
 */
@Mapper
public interface PaymentPgConfigMapper {

    /**
     * PG사별 설정 조회
     * @param pgCompany PG사 이름
     * @return PG 설정
     */
    Optional<PaymentPgConfig> selectByCompany(@Param("pgCompany") String pgCompany);

    /**
     * 모든 PG 설정 조회 (활성화된 것만)
     * @return PG 설정 목록
     */
    List<PaymentPgConfig> selectAllEnabled();

    /**
     * 모든 PG 설정 조회
     * @return PG 설정 목록
     */
    List<PaymentPgConfig> selectAll();

    /**
     * PG사 가중치 업데이트
     * @param pgCompany PG사 이름
     * @param weight 새로운 가중치
     */
    void updateWeight(@Param("pgCompany") String pgCompany, @Param("weight") Integer weight);

    /**
     * PG사 활성화 상태 업데이트
     * @param pgCompany PG사 이름
     * @param enabled 활성화 여부
     */
    void updateEnabled(@Param("pgCompany") String pgCompany, @Param("enabled") Boolean enabled);
}
