package com.payment.api.app.service.payment.gateway;

import com.payment.api.app.entity.PaymentPgConfig;
import com.payment.api.app.repository.payment.PaymentPgConfigMapper;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * PG 설정 서비스
 * - PG사별 설정 조회 및 관리
 */
@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PaymentPgConfigService {

    private final PaymentPgConfigMapper pgConfigMapper;

    /**
     * 활성화된 PG 설정 조회 (캐시)
     * @return 활성화된 PG 설정 목록
     */
    @Cacheable(value = "pgConfigs", key = "'enabled'")
    public List<PgConfigInfo> getEnabledConfigs() {
        log.debug("Fetching enabled PG configs");
        return pgConfigMapper.selectAllEnabled().stream()
                .map(this::mapToConfigInfo)
                .collect(Collectors.toList());
    }

    /**
     * 모든 PG 설정 조회
     * @return PG 설정 목록
     */
    public List<PgConfigInfo> getAllConfigs() {
        log.debug("Fetching all PG configs");
        return pgConfigMapper.selectAll().stream()
                .map(this::mapToConfigInfo)
                .collect(Collectors.toList());
    }

    /**
     * PG사별 설정 조회
     * @param pgCompany PG사명
     * @return PG 설정
     */
    public PgConfigInfo getConfig(String pgCompany) {
        log.debug("Fetching PG config for: {}", pgCompany);
        return pgConfigMapper.selectByCompany(pgCompany)
                .map(this::mapToConfigInfo)
                .orElse(null);
    }

    /**
     * 가중치 업데이트
     * @param pgCompany PG사명
     * @param weight 새로운 가중치
     */
    @Transactional
    @CacheEvict(value = "pgConfigs", key = "'enabled'")
    public void updateWeight(String pgCompany, Integer weight) {
        if (weight == null || weight <= 0) {
            throw new IllegalArgumentException("가중치는 0보다 커야 합니다.");
        }
        log.info("Updating weight for PG company: {} to {}", pgCompany, weight);
        pgConfigMapper.updateWeight(pgCompany, weight);
    }

    /**
     * 활성화 상태 업데이트
     * @param pgCompany PG사명
     * @param enabled 활성화 여부
     */
    @Transactional
    @CacheEvict(value = "pgConfigs", key = "'enabled'")
    public void updateEnabled(String pgCompany, Boolean enabled) {
        log.info("Updating enabled status for PG company: {} to {}", pgCompany, enabled);
        pgConfigMapper.updateEnabled(pgCompany, enabled);
    }

    /**
     * Entity -> DTO 변환
     */
    private PgConfigInfo mapToConfigInfo(PaymentPgConfig entity) {
        return PgConfigInfo.builder()
                .configId(entity.getConfigId())
                .pgCompany(entity.getPgCompany())
                .weight(entity.getWeight() != null ? entity.getWeight() : 50)
                .enabled(entity.getEnabled() != null ? entity.getEnabled() : true)
                .clientKey(entity.getClientKey())
                .secretKey(entity.getSecretKey())
                .signKey(entity.getSignKey())
                .apiKey(entity.getApiKey())
                .hashKey(entity.getHashKey())
                .apiEndpoint(entity.getApiEndpoint())
                .build();
    }

    /**
     * PG 설정 DTO
     */
    @Data
    public static class PgConfigInfo {
        private Long configId;
        private String pgCompany;
        private Integer weight;
        private Boolean enabled;
        private String clientKey;
        private String secretKey;
        private String signKey;
        private String apiKey;
        private String hashKey;
        private String apiEndpoint;

        // Builder pattern
        public static Builder builder() {
            return new Builder();
        }

        public static class Builder {
            private Long configId;
            private String pgCompany;
            private Integer weight;
            private Boolean enabled;
            private String clientKey;
            private String secretKey;
            private String signKey;
            private String apiKey;
            private String hashKey;
            private String apiEndpoint;

            public Builder configId(Long configId) {
                this.configId = configId;
                return this;
            }

            public Builder pgCompany(String pgCompany) {
                this.pgCompany = pgCompany;
                return this;
            }

            public Builder weight(Integer weight) {
                this.weight = weight;
                return this;
            }

            public Builder enabled(Boolean enabled) {
                this.enabled = enabled;
                return this;
            }

            public Builder clientKey(String clientKey) {
                this.clientKey = clientKey;
                return this;
            }

            public Builder secretKey(String secretKey) {
                this.secretKey = secretKey;
                return this;
            }

            public Builder signKey(String signKey) {
                this.signKey = signKey;
                return this;
            }

            public Builder apiKey(String apiKey) {
                this.apiKey = apiKey;
                return this;
            }

            public Builder hashKey(String hashKey) {
                this.hashKey = hashKey;
                return this;
            }

            public Builder apiEndpoint(String apiEndpoint) {
                this.apiEndpoint = apiEndpoint;
                return this;
            }

            public PgConfigInfo build() {
                PgConfigInfo info = new PgConfigInfo();
                info.configId = this.configId;
                info.pgCompany = this.pgCompany;
                info.weight = this.weight;
                info.enabled = this.enabled;
                info.clientKey = this.clientKey;
                info.secretKey = this.secretKey;
                info.signKey = this.signKey;
                info.apiKey = this.apiKey;
                info.hashKey = this.hashKey;
                info.apiEndpoint = this.apiEndpoint;
                return info;
            }
        }
    }
}
