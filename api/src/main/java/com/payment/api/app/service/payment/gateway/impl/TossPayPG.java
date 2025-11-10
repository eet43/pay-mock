package com.payment.api.app.service.payment.gateway.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.payment.api.app.service.payment.gateway.PaymentGateway;
import com.payment.api.app.service.payment.gateway.PaymentPgConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

/**
 * 토스페이먼츠 (Toss Payments) 결제 게이트웨이 구현체
 *
 * 공식 API 명세: https://docs.tosspayments.com/
 *
 * 흐름:
 * 1. 결제 준비 (Frontend): getAuthRequestInfo() → clientKey 반환 → SDK 로드
 * 2. 사용자가 결제정보 입력 및 승인
 * 3. SDK → Backend: paymentKey (query parameter) 반환
 * 4. 결제 승인 (approve): paymentKey 기반 확정 API 호출
 * 5. 환불 (refund): paymentKey 기반 환불 API 호출
 *
 * 승인 API:
 * - Endpoint: POST /v1/payments/{paymentKey}/confirm
 * - Authorization: Basic Auth (secretKey)
 * - 요청 본문: { "orderId": "...", "amount": 1000 }
 */
@Component("tossPayPG")
@Slf4j
@RequiredArgsConstructor
public class TossPayPG implements PaymentGateway {

    private final PaymentPgConfigService pgConfigService;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    private static final String PG_COMPANY = "TOSS_PAY";
    private static final String TOSS_API_URL = "https://api.tosspayments.com";
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * 결제 준비 - 결제 위젯 초기화 정보 반환
     * Frontend에서 SDK 로드 시 필요한 clientKey와 메타 정보 반환
     */
    @Override
    public PaymentAuthRequestInfo getAuthRequestInfo(PaymentAuthRequest request) {
        log.info("TossPayPG getAuthRequestInfo called - merchantId: {}, amount: {}",
                request.merchantId, request.paymentAmount);

        PaymentPgConfigService.PgConfigInfo config = pgConfigService.getConfig(PG_COMPANY);
        if (config == null) {
            throw new RuntimeException("토스페이먼츠 설정을 찾을 수 없습니다.");
        }

        PaymentAuthRequestInfo info = new PaymentAuthRequestInfo();

        // 1. 토스페이먼츠 SDK 필수 필드
        info.mid = config.getClientKey();              // 토스페이 클라이언트 키
        info.moduleUrl = "https://js.tosspayments.com/v1/payment-widget";  // SDK URL

        // 2. 주문 정보
        info.oid = request.merchantId;                 // 주문 ID (하이픈 제거)
        info.price = request.paymentAmount;            // 결제액 (실제 결제액, 포인트 제외)
        info.goodName = request.goodName;              // 상품명

        // 3. 구매자 정보
        info.buyerName = request.buyerName;
        info.buyerEmail = request.buyerEmail;
        info.buyerTel = cleanPhoneNumber(request.buyerPhone);  // 전화번호에서 특수문자 제거

        // 4. Redirect URL
        info.returnUrl = request.returnUrl;            // 결제 완료 후 리다이렉트 URL

        // 5. 타임스탐프 및 추가 정보
        info.timestamp = System.currentTimeMillis();

        log.info("TossPayPG authInfo created - clientKey: {}, orderId: {}, amount: {}",
                info.mid, info.oid, info.price);

        return info;
    }

    /**
     * 결제 승인 (최종 결제 확정)
     *
     * Frontend에서 결제 완료 후 paymentKey를 받아 서버에서 최종 확정
     *
     * 요청 파라미터:
     * - authToken: 토스페이먼츠에서 제공한 paymentKey
     * - authUrl: 미사용 (토스페이는 고정 URL 사용)
     * - orderId: 주문 ID
     * - amount: 결제액
     */
    @Override
    public PaymentApprovalResponse approve(PaymentApprovalRequest request) {
        log.info("TossPayPG approve called - orderId: {}, amount: {}, paymentKey: {}",
                request.orderId, request.amount, request.authToken);

        PaymentPgConfigService.PgConfigInfo config = pgConfigService.getConfig(PG_COMPANY);
        if (config == null) {
            throw new RuntimeException("토스페이먼츠 설정을 찾을 수 없습니다.");
        }

        // paymentKey가 없으면 실패
        if (request.authToken == null || request.authToken.isEmpty()) {
            throw new IllegalArgumentException("결제 키(paymentKey)가 필요합니다.");
        }

        // secretKey 검증
        if (config.getSecretKey() == null || config.getSecretKey().isEmpty()) {
            log.error("TossPayPG - Missing secretKey in configuration");
            throw new RuntimeException("토스페이먼츠 Secret Key 설정이 없습니다.");
        }

        try {
            // 1. Basic Auth 헤더 생성 (secretKey:)
            String auth = Base64.getEncoder().encodeToString(
                    (config.getSecretKey() + ":").getBytes(StandardCharsets.UTF_8)
            );

            // 2. HTTP 헤더 설정
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Basic " + auth);
            headers.set("charset", "UTF-8");

            // 3. 요청 본문 생성
            // 토스페이먼츠 v1 API: paymentKey 기반 확정
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("orderId", request.orderId);       // 주문 ID
            requestBody.put("amount", request.amount);         // 결제액 (필수: 위변조 방지)

            String requestJson = objectMapper.writeValueAsString(requestBody);
            log.debug("TossPayPG approve request body: {}", requestJson);

            HttpEntity<String> entity = new HttpEntity<>(requestJson, headers);

            // 4. 토스페이먼츠 승인 확정 API 호출
            // Endpoint: POST https://api.tosspayments.com/v1/payments/{paymentKey}/confirm
            String approveUrl = TOSS_API_URL + "/v1/payments/" + request.authToken + "/confirm";
            log.info("Calling Toss Payments API: POST {}", approveUrl);
            log.debug("Request headers - Authorization: Basic [****], Content-Type: application/json");
            log.debug("Request body: {}", requestJson);

            ResponseEntity<Map> response = restTemplate.postForEntity(
                    approveUrl,
                    entity,
                    Map.class
            );

            log.info("TossPayPG approve response status: {}", response.getStatusCode());

            // 5. 응답 파싱 및 처리
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                log.debug("TossPayPG approve response body: {}", response.getBody());
                return parseTossApprovalResponse(response.getBody(), request);
            } else {
                // 에러 응답 상세 로깅
                String errorBody = response.getBody() != null ? response.getBody().toString() : "No response body";
                log.error("TossPayPG approve failed - Status: {}, Body: {}", response.getStatusCode(), errorBody);
                throw new RuntimeException("토스페이먼츠 승인 실패: " + response.getStatusCode() + " - " + errorBody);
            }

        } catch (RuntimeException e) {
            log.error("TossPayPG approve failed - RuntimeException: {}", e.getMessage(), e);
            throw e;
        } catch (Exception e) {
            log.error("TossPayPG approve failed - Exception: {}", e.getMessage(), e);
            throw new RuntimeException("토스페이먼츠 결제 승인 실패: " + e.getMessage(), e);
        }
    }

    /**
     * 부분 환불
     *
     * paymentKey 기반 부분환불 API 호출
     */
    @Override
    public PaymentRefundResponse refund(PaymentRefundRequest request) {
        log.info("TossPayPG refund called - paymentKey: {}, refundAmount: {}",
                request.pgPaymentId, request.refundAmount);

        if (request.pgPaymentId == null || request.pgPaymentId.isEmpty()) {
            throw new IllegalArgumentException("결제 키(paymentKey)가 필요합니다.");
        }

        if (request.refundAmount <= 0) {
            throw new IllegalArgumentException("환불액은 0보다 커야 합니다.");
        }

        PaymentPgConfigService.PgConfigInfo config = pgConfigService.getConfig(PG_COMPANY);
        if (config == null) {
            throw new RuntimeException("토스페이먼츠 설정을 찾을 수 없습니다.");
        }

        try {
            // 1. Basic Auth 헤더 생성 (secretKey:)
            String auth = Base64.getEncoder().encodeToString(
                    (config.getSecretKey() + ":").getBytes(StandardCharsets.UTF_8)
            );

            // 2. HTTP 헤더 설정
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Basic " + auth);
            headers.set("charset", "UTF-8");

            // 3. 요청 본문 생성 (부분환불)
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("cancelAmount", request.refundAmount);  // 환불액
            if (request.refundReason != null && !request.refundReason.isEmpty()) {
                requestBody.put("cancelReason", request.refundReason);  // 환불 사유
            }

            String requestJson = objectMapper.writeValueAsString(requestBody);
            log.debug("TossPayPG refund request body: {}", requestJson);

            HttpEntity<String> entity = new HttpEntity<>(requestJson, headers);

            // 4. 토스페이먼츠 부분환불 API 호출
            // Endpoint: POST /v1/payments/{paymentKey}/refunds
            String refundUrl = TOSS_API_URL + "/v1/payments/" + request.pgPaymentId + "/refunds";
            log.debug("Calling Toss Payments refund API: {}", refundUrl);

            ResponseEntity<Map> response = restTemplate.postForEntity(
                    refundUrl,
                    entity,
                    Map.class
            );

            log.info("TossPayPG refund response status: {}", response.getStatusCode());

            // 5. 응답 파싱
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                return parseTossRefundResponse(response.getBody(), request);
            } else {
                throw new RuntimeException("토스페이먼츠 환불 실패: " + response.getStatusCode());
            }

        } catch (RuntimeException e) {
            log.error("TossPayPG refund failed - RuntimeException", e);
            throw e;
        } catch (Exception e) {
            log.error("TossPayPG refund failed", e);
            throw new RuntimeException("토스페이먼츠 부분환불 실패: " + e.getMessage(), e);
        }
    }

    /**
     * 전체 환불 (결제 취소)
     *
     * paymentKey 기반 전체환불 API 호출
     */
    @Override
    public PaymentTotalRefundResponse totalRefund(PaymentTotalRefundRequest request) {
        log.info("TossPayPG totalRefund called - paymentKey: {}", request.pgPaymentId);

        if (request.pgPaymentId == null || request.pgPaymentId.isEmpty()) {
            throw new IllegalArgumentException("결제 키(paymentKey)가 필요합니다.");
        }

        PaymentPgConfigService.PgConfigInfo config = pgConfigService.getConfig(PG_COMPANY);
        if (config == null) {
            throw new RuntimeException("토스페이먼츠 설정을 찾을 수 없습니다.");
        }

        try {
            // 1. Basic Auth 헤더 생성
            String auth = Base64.getEncoder().encodeToString(
                    (config.getSecretKey() + ":").getBytes(StandardCharsets.UTF_8)
            );

            // 2. HTTP 헤더 설정
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Basic " + auth);
            headers.set("charset", "UTF-8");

            // 3. 요청 본문 생성 (전체환불 = cancelAmount 미입력)
            Map<String, Object> requestBody = new HashMap<>();
            if (request.refundReason != null && !request.refundReason.isEmpty()) {
                requestBody.put("cancelReason", request.refundReason);
            }

            String requestJson = objectMapper.writeValueAsString(requestBody);
            log.debug("TossPayPG totalRefund request body: {}", requestJson);

            HttpEntity<String> entity = new HttpEntity<>(requestJson, headers);

            // 4. 토스페이먼츠 전체환불 API 호출
            // Endpoint: POST /v1/payments/{paymentKey}/refunds (cancelAmount 미입력 시 전액)
            String refundUrl = TOSS_API_URL + "/v1/payments/" + request.pgPaymentId + "/refunds";
            log.debug("Calling Toss Payments totalRefund API: {}", refundUrl);

            ResponseEntity<Map> response = restTemplate.postForEntity(
                    refundUrl,
                    entity,
                    Map.class
            );

            log.info("TossPayPG totalRefund response status: {}", response.getStatusCode());

            // 5. 응답 파싱
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                return parssTossTotalRefundResponse(response.getBody());
            } else {
                throw new RuntimeException("토스페이먼츠 전체환불 실패: " + response.getStatusCode());
            }

        } catch (RuntimeException e) {
            log.error("TossPayPG totalRefund failed - RuntimeException", e);
            throw e;
        } catch (Exception e) {
            log.error("TossPayPG totalRefund failed", e);
            throw new RuntimeException("토스페이먼츠 전체환불 실패: " + e.getMessage(), e);
        }
    }

    /**
     * 망취소 (통신 장애 시 긴급 취소)
     * 토스페이먼츠는 망취소를 미지원합니다.
     */
    @Override
    public PaymentCancelResponse cancelTransaction(PaymentCancelRequest request) {
        log.warn("TossPayPG cancelTransaction called - NOT SUPPORTED");

        PaymentCancelResponse response = new PaymentCancelResponse();
        response.resultCode = "9999";
        response.resultMsg = "토스페이먼츠는 망취소를 지원하지 않습니다. 일반 환불 API를 사용해주세요.";

        return response;
    }

    @Override
    public String getCompanyName() {
        return PG_COMPANY;
    }

    /**
     * 토스페이먼츠 v1 승인 응답 파싱
     *
     * 응답 예시 (성공):
     * {
     *   "version": "2.0",
     *   "paymentKey": "5EnNZRJGvaBX7zk2yd8ydw26XvwXkLrx9POLqKQjmAw4b0e1",
     *   "type": "NORMAL",
     *   "orderId": "a4CWyWY5m89PNh7xJwhk1",
     *   "orderName": "상품명",
     *   "mId": "tosspayments",
     *   "currency": "KRW",
     *   "method": "CARD",
     *   "totalAmount": 1000,
     *   "balanceAmount": 0,
     *   "status": "DONE",
     *   "requestedAt": "2025-11-03T14:20:19+09:00",
     *   "approvedAt": "2025-11-03T14:20:20+09:00",
     *   "receipt": {
     *     "url": "https://..."
     *   },
     *   "card": {
     *     "cardNumber": "...",
     *     "cardType": "신용카드",
     *     ...
     *   }
     * }
     */
    private PaymentApprovalResponse parseTossApprovalResponse(Map<String, Object> responseBody, PaymentApprovalRequest request) {
        PaymentApprovalResponse response = new PaymentApprovalResponse();

        try {
            String status = (String) responseBody.getOrDefault("status", "");

            if ("DONE".equals(status)) {  // 성공
                response.pgPaymentId = (String) responseBody.get("paymentKey");     // 결제 키
                response.transactionId = (String) responseBody.get("orderId");      // 주문 ID
                response.resultCode = "0000";
                response.resultMsg = "승인 완료";
                response.approvedAmount = Long.parseLong(
                        responseBody.get("totalAmount").toString()
                );
                response.paymentMethod = (String) responseBody.get("method");       // CARD 등

                // receipt 객체에서 url 추출
                Map<String, Object> receipt = (Map<String, Object>) responseBody.get("receipt");
                if (receipt != null) {
                    response.receiptUrl = (String) receipt.get("url");
                }

                response.applDate = extractDate((String) responseBody.get("approvedAt"));
                response.applTime = extractTime((String) responseBody.get("approvedAt"));

                log.info("TossPayPG approval success - paymentKey: {}, amount: {}",
                        response.pgPaymentId, response.approvedAmount);
            } else {
                // 실패
                response.resultCode = "9999";
                response.resultMsg = "토스페이먼츠 승인 실패: " + status;

                log.warn("TossPayPG approval failed - status: {}", status);
            }
        } catch (Exception e) {
            log.error("TossPayPG approval response parsing failed", e);
            response.resultCode = "9999";
            response.resultMsg = "응답 파싱 실패: " + e.getMessage();
        }

        return response;
    }

    /**
     * 토스페이먼츠 부분환불 응답 파싱
     *
     * 응답 예시 (성공):
     * {
     *   "refundStatus": "SUCCEED",
     *   "refunds": [
     *     {
     *       "refundId": "REF-2025110314202100",
     *       "cancelAmount": 10000,
     *       "cancelReason": "고객요청",
     *       "taxFreeAmount": 0,
     *       "refundableAmount": 90000,
     *       "easyPayDiscountAmount": 0,
     *       "createdAt": "2025-11-03T14:20:21+09:00"
     *     }
     *   ]
     * }
     */
    private PaymentRefundResponse parseTossRefundResponse(Map<String, Object> responseBody,
                                                         PaymentRefundRequest request) {
        PaymentRefundResponse response = new PaymentRefundResponse();

        try {
            String refundStatus = (String) responseBody.getOrDefault("refundStatus", "");

            if ("SUCCEED".equals(refundStatus)) {  // 성공
                // refunds 배열에서 첫 번째 환불 정보 추출
                java.util.List<Map<String, Object>> refunds =
                        (java.util.List<Map<String, Object>>) responseBody.get("refunds");

                if (refunds != null && !refunds.isEmpty()) {
                    Map<String, Object> refundInfo = refunds.get(0);
                    response.pgRefundId = (String) refundInfo.get("refundId");
                    response.refundAmount = Long.parseLong(refundInfo.get("cancelAmount").toString());
                } else {
                    response.refundAmount = request.refundAmount;
                }

                response.resultCode = "0000";
                response.resultMsg = "부분환불 완료";

                log.info("TossPayPG refund success - refundAmount: {}", response.refundAmount);
            } else {
                // 실패
                response.resultCode = "9999";
                response.resultMsg = "토스페이먼츠 환불 실패: " + refundStatus;

                log.warn("TossPayPG refund failed - status: {}", refundStatus);
            }
        } catch (Exception e) {
            log.error("TossPayPG refund response parsing failed", e);
            response.resultCode = "9999";
            response.resultMsg = "응답 파싱 실패: " + e.getMessage();
        }

        return response;
    }

    /**
     * 토스페이먼츠 전체환불 응답 파싱
     *
     * 응답 예시 (성공):
     * {
     *   "refundStatus": "SUCCEED",
     *   "refunds": [
     *     {
     *       "refundId": "REF-2025110314202100",
     *       "cancelAmount": 150000,
     *       "cancelReason": "고객요청",
     *       "taxFreeAmount": 0,
     *       "refundableAmount": 0,
     *       "easyPayDiscountAmount": 0,
     *       "createdAt": "2025-11-03T14:20:21+09:00"
     *     }
     *   ]
     * }
     */
    private PaymentTotalRefundResponse parssTossTotalRefundResponse(Map<String, Object> responseBody) {
        PaymentTotalRefundResponse response = new PaymentTotalRefundResponse();

        try {
            String refundStatus = (String) responseBody.getOrDefault("refundStatus", "");

            if ("SUCCEED".equals(refundStatus)) {  // 성공
                // refunds 배열에서 첫 번째 환불 정보 추출
                java.util.List<Map<String, Object>> refunds =
                        (java.util.List<Map<String, Object>>) responseBody.get("refunds");

                if (refunds != null && !refunds.isEmpty()) {
                    Map<String, Object> refundInfo = refunds.get(0);
                    response.pgRefundId = (String) refundInfo.get("refundId");

                    String createdAt = (String) refundInfo.get("createdAt");
                    response.cancelDate = extractDate(createdAt);
                    response.cancelTime = extractTime(createdAt);
                }

                response.resultCode = "0000";
                response.resultMsg = "전체환불 완료";

                log.info("TossPayPG totalRefund success - refundId: {}", response.pgRefundId);
            } else {
                // 실패
                response.resultCode = "9999";
                response.resultMsg = "토스페이먼츠 전체환불 실패: " + refundStatus;

                log.warn("TossPayPG totalRefund failed - status: {}", refundStatus);
            }
        } catch (Exception e) {
            log.error("TossPayPG totalRefund response parsing failed", e);
            response.resultCode = "9999";
            response.resultMsg = "응답 파싱 실패: " + e.getMessage();
        }

        return response;
    }

    /**
     * ISO 8601 날짜 문자열에서 날짜 부분 추출 (YYYYMMDD)
     * 예: "2025-11-03T14:20:20+09:00" → "20251103"
     */
    private String extractDate(String isoDateTime) {
        if (isoDateTime == null || isoDateTime.isEmpty()) {
            return "";
        }
        try {
            return isoDateTime.substring(0, 10).replace("-", "");
        } catch (Exception e) {
            return "";
        }
    }

    /**
     * ISO 8601 날짜 문자열에서 시간 부분 추출 (hhmmss)
     * 예: "2025-11-03T14:20:20+09:00" → "142020"
     */
    private String extractTime(String isoDateTime) {
        if (isoDateTime == null || isoDateTime.isEmpty()) {
            return "";
        }
        try {
            return isoDateTime.substring(11, 19).replace(":", "");
        } catch (Exception e) {
            return "";
        }
    }

    /**
     * 전화번호에서 특수문자 제거
     * 토스페이먼츠 API는 숫자만 포함된 전화번호를 요구합니다.
     * 예: "010-1234-5678" → "01012345678"
     */
    private String cleanPhoneNumber(String phone) {
        if (phone == null || phone.isEmpty()) {
            return "";
        }
        return phone.replaceAll("[^0-9]", "");  // 숫자만 남김
    }
}
