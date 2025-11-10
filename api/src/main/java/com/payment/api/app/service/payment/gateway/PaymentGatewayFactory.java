package com.payment.api.app.service.payment.gateway;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;

/**
 * 결제 게이트웨이 팩토리
 * - 가중치 기반 PG사 자동 선택
 * - 전략 패턴으로 PG사별 구현체 관리
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class PaymentGatewayFactory {

    private final Map<String, PaymentGateway> paymentGateways;
    private final PaymentPgConfigService pgConfigService;
    private static final Random RANDOM = new Random();

    /**
     * 결제 방법에 따라 PG사 자동 선택
     * - paymentMethod가 'CARD'인 경우 가중치 기반으로 선택
     * - paymentMethod가 'POINT'인 경우 null 반환
     *
     * @param paymentMethod 결제 방법 (CARD, POINT)
     * @return 선택된 PaymentGateway
     * @throws IllegalArgumentException 활성화된 PG사 없음
     */
    public PaymentGateway selectPG(String paymentMethod) {
        if (!"CARD".equals(paymentMethod)) {
            log.debug("Payment method is not CARD, returning null for PG selection");
            return null;
        }

        // 활성화된 PG 설정 조회
        List<PaymentPgConfigService.PgConfigInfo> enabledConfigs = pgConfigService.getEnabledConfigs();
        if (enabledConfigs.isEmpty()) {
            log.error("No enabled payment gateways found");
            throw new IllegalArgumentException("사용 가능한 결제 수단이 없습니다.");
        }

        // 가중치 합계 계산
        long totalWeight = enabledConfigs.stream()
                .mapToLong(config -> config.getWeight())
                .sum();

        if (totalWeight <= 0) {
            log.error("Total weight is 0 or negative");
            throw new IllegalArgumentException("결제 수단 가중치 설정이 올바르지 않습니다.");
        }

        // 0부터 totalWeight 사이의 랜덤 값 생성
        long randomValue = RANDOM.nextLong(totalWeight);
        log.debug("Random value: {}, Total weight: {}", randomValue, totalWeight);

        // 누적 가중치로 PG사 선택
        long cumulativeWeight = 0;
        String selectedCompany = null;

        for (PaymentPgConfigService.PgConfigInfo config : enabledConfigs) {
            cumulativeWeight += config.getWeight();
            if (randomValue < cumulativeWeight) {
                selectedCompany = config.getPgCompany();
                break;
            }
        }

        if (selectedCompany == null) {
            selectedCompany = enabledConfigs.get(enabledConfigs.size() - 1).getPgCompany();
        }

        log.info("Selected PG company: {} based on weight distribution", selectedCompany);
        return getPG(selectedCompany);
    }

    /**
     * 특정 PG사로 명시적 선택
     *
     * @param pgCompany PG사명 (INICIS, TOSS_PAY)
     * @return PaymentGateway 구현체
     * @throws IllegalArgumentException PG사를 찾을 수 없음
     */
    public PaymentGateway getPG(String pgCompany) {
        // PG사별 컴포넌트명 매핑
        String beanName = pgCompanyToBeanName(pgCompany);

        PaymentGateway gateway = paymentGateways.get(beanName);
        if (gateway == null) {
            log.error("Payment gateway not found for company: {}", pgCompany);
            throw new IllegalArgumentException("지원하지 않는 결제 수단입니다: " + pgCompany);
        }

        log.debug("Retrieved payment gateway: {} ({})", beanName, gateway.getCompanyName());
        return gateway;
    }

    /**
     * 모든 활성화된 PG 설정 조회
     *
     * @return PG 설정 목록
     */
    public List<PaymentPgConfigService.PgConfigInfo> getAllPGConfigs() {
        return pgConfigService.getAllConfigs();
    }

    /**
     * 활성화된 PG 설정 조회
     *
     * @return 활성화된 PG 설정 목록
     */
    public List<PaymentPgConfigService.PgConfigInfo> getEnabledPGConfigs() {
        return pgConfigService.getEnabledConfigs();
    }

    /**
     * PG사명을 Spring Bean 이름으로 변환
     *
     * @param pgCompany PG사명
     * @return Bean 이름
     */
    private String pgCompanyToBeanName(String pgCompany) {
        if (pgCompany == null) {
            return null;
        }

        return switch (pgCompany.toUpperCase()) {
            case "INICIS" -> "inicisPG";
            case "TOSS_PAY" -> "tossPayPG";
            default -> pgCompany.toLowerCase() + "PG";
        };
    }

    /**
     * 가중치 업데이트
     *
     * @param pgCompany PG사명
     * @param weight 새로운 가중치
     */
    public void updateWeight(String pgCompany, Integer weight) {
        if (weight == null || weight <= 0) {
            throw new IllegalArgumentException("가중치는 0보다 커야 합니다.");
        }
        pgConfigService.updateWeight(pgCompany, weight);
        log.info("Updated weight for {}: {}", pgCompany, weight);
    }

    /**
     * PG사 활성화 상태 업데이트
     *
     * @param pgCompany PG사명
     * @param enabled 활성화 여부
     */
    public void updateEnabled(String pgCompany, Boolean enabled) {
        pgConfigService.updateEnabled(pgCompany, enabled);
        log.info("Updated enabled status for {}: {}", pgCompany, enabled);
    }
}
