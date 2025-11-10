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
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

/**
 * KG이니시스 결제 게이트웨이 구현
 * - 인증(결제창) 및 승인(API) 처리
 */
@Component("inicisPG")
@Slf4j
@RequiredArgsConstructor
public class InicisPG implements PaymentGateway {

    private final PaymentPgConfigService pgConfigService;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    private static final String PG_COMPANY = "INICIS";
    // 승인 URL은 인증 결과에서 받은 authUrl을 사용하므로 기본값 제거
    private static final String INICIS_REFUND_URL = "https://iniapi.inicis.com/v2/pg/partialRefund";
    private static final String INICIS_TOTAL_REFUND_URL = "https://iniapi.inicis.com/v2/pg/refund";
    private static final String INICIS_CANCEL_URL = "https://api.inicis.com/v2/pg/cancel";

    /**
     * 결제 승인 (인증 후 최종 결제 처리)
     * - authToken 검증
     * - signature, verification 생성
     * - 이니시스 승인 API 호출
     * - 응답 파싱 및 검증
     */
    @Override
    public PaymentApprovalResponse approve(PaymentApprovalRequest request) {
        log.info("InicisPG approve called for orderId: {}, amount: {}", request.orderId, request.amount);

        // 필수 파라미터 검증
        if (request.authToken == null || request.authToken.isEmpty()) {
            throw new IllegalArgumentException("인증 토큰이 필요합니다.");
        }

        if (request.authUrl == null || request.authUrl.isEmpty()) {
            throw new IllegalArgumentException("승인요청 URL (authUrl)이 필요합니다. 인증 결과에서 수신한 authUrl을 전달해주세요.");
        }

        PaymentPgConfigService.PgConfigInfo config = pgConfigService.getConfig(PG_COMPANY);
        if (config == null) {
            throw new RuntimeException("이니시스 설정을 찾을 수 없습니다.");
        }

        try {
            // 1. 요청 파라미터 생성
            long timestamp = System.currentTimeMillis();
            String signKey = config.getSignKey();
            String mid = config.getClientKey();

            // 2. 해시 생성 (NVP 방식: key=value&key=value)
            // signature: SHA256(authToken=authTokenValue&timestamp=timestampValue)
            String signaturePlainText = "authToken=" + request.authToken + "&timestamp=" + timestamp;
            String signature = generateSHA256Hex(signaturePlainText);

            // verification: SHA256(authToken=authTokenValue&signKey=signKeyValue&timestamp=timestampValue)
            String verificationPlainText = "authToken=" + request.authToken + "&signKey=" + signKey + "&timestamp=" + timestamp;
            String verification = generateSHA256Hex(verificationPlainText);

            log.debug("Generated signature and verification for approval");

            // 3. HTTP 요청 헤더 설정 (application/x-www-form-urlencoded)
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            headers.set("charset", "UTF-8");

            // 4. 요청 본문 작성 (application/x-www-form-urlencoded 형식)
            MultiValueMap<String, String> requestBody = new LinkedMultiValueMap<>();
            requestBody.add("mid", mid);
            requestBody.add("authToken", request.authToken);
            requestBody.add("timestamp", String.valueOf(timestamp));
            requestBody.add("signature", signature);
            requestBody.add("verification", verification);
            requestBody.add("price", String.valueOf(request.amount));
            requestBody.add("format", "JSON");
            requestBody.add("charset", "UTF-8");
            requestBody.add("resultLanguage", "ko");

            HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(requestBody, headers);

            log.debug("Calling Inicis approval API with authUrl={}, mid={}, amount={}",
                    request.authUrl, mid, request.amount);

            // 5. 이니시스 승인 API 호출 (동적 authUrl 사용)
            ResponseEntity<Map> response = restTemplate.postForEntity(
                    request.authUrl,
                    entity,
                    Map.class
            );

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Map<String, Object> responseBody = response.getBody();
                return parseApprovalResponse(responseBody, request);
            } else {
                throw new RuntimeException("이니시스 API 호출 실패: HTTP " + response.getStatusCode());
            }

        } catch (RestClientException e) {
            log.error("이니시스 API 호출 중 네트워크 오류", e);
            throw new RuntimeException("이니시스 API 호출 실패: " + e.getMessage(), e);
        } catch (Exception e) {
            log.error("InicisPG approval failed", e);
            throw new RuntimeException("이니시스 결제 승인 실패", e);
        }
    }

    /**
     * 이니시스 승인 API 응답 파싱
     */
    private PaymentApprovalResponse parseApprovalResponse(Map<String, Object> responseBody, PaymentApprovalRequest request) {
        PaymentApprovalResponse response = new PaymentApprovalResponse();

        // 응답 코드 확인
        String resultCode = (String) responseBody.getOrDefault("resultCode", "");
        if ("0000".equals(resultCode)) {
            // 성공
            response.pgPaymentId = (String) responseBody.getOrDefault("tid", "INI-" + System.currentTimeMillis());
            response.transactionId = (String) responseBody.getOrDefault("authCode", "");
            response.resultCode = resultCode;
            response.resultMsg = (String) responseBody.getOrDefault("resultMsg", "승인 완료");
            response.approvedAmount = request.amount;
            response.receiptUrl = "https://stdpay.inicis.com/receipt/" + response.pgPaymentId;
            response.paymentMethod = "CARD";
            response.applDate = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
            response.applTime = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HHmmss"));

            log.info("InicisPG approval success: resultCode={}, tid={}", resultCode, response.pgPaymentId);
        } else {
            // 실패
            response.pgPaymentId = null;
            response.transactionId = null;
            response.resultCode = resultCode;
            response.resultMsg = (String) responseBody.getOrDefault("resultMsg", "승인 실패");
            response.approvedAmount = 0L;

            log.warn("InicisPG approval failed: resultCode={}, resultMsg={}", resultCode, response.resultMsg);
        }

        return response;
    }

    /**
     * 결제 환불 (부분/전체)
     * - 이니시스 V2 API 사용
     * - 부분환불: https://iniapi.inicis.com/v2/pg/partialRefund
     * - 전체환불: https://iniapi.inicis.com/v2/pg/refund
     */
    @Override
    public PaymentRefundResponse refund(PaymentRefundRequest request) {
        log.info("InicisPG refund called for tid: {}, amount: {}", request.pgPaymentId, request.refundAmount);

        if (request.pgPaymentId == null || request.pgPaymentId.isEmpty()) {
            throw new IllegalArgumentException("거래 번호(TID)가 필요합니다.");
        }

        if (request.refundAmount <= 0) {
            throw new IllegalArgumentException("환불액은 0보다 커야 합니다.");
        }

        PaymentPgConfigService.PgConfigInfo config = pgConfigService.getConfig(PG_COMPANY);
        if (config == null) {
            throw new RuntimeException("이니시스 설정을 찾을 수 없습니다.");
        }

        try {
            // 1. V2 API 요청 파라미터 생성
            long timestamp = System.currentTimeMillis();
            String apiKey = config.getApiKey();  // iniApiKey
            String mid = config.getClientKey();

            // 2. JSON Body 생성 (data 객체)
            Map<String, Object> dataMap = new HashMap<>();
            dataMap.put("tid", request.pgPaymentId);
            dataMap.put("msg", request.refundReason != null ? request.refundReason : "고객 요청 취소");
            dataMap.put("price", request.refundAmount);
            // ✅ INICIS V2 API 필수: confirmPrice (환불 후 남은 금액, 0이어도 필수)
            dataMap.put("confirmPrice", request.confirmPrice != null ? request.confirmPrice : 0);

            String dataJson = objectMapper.writeValueAsString(dataMap);

            // 3. hashData 생성: SHA512(INIAPIKey + mid + type + timestamp + data)
            String hashTarget = apiKey + mid + "partialRefund" + timestamp + dataJson;
            String hashData = generateSHA512(hashTarget);

            log.debug("Generated hashData for refund request");

            // 4. HTTP 요청 헤더 설정
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("charset", "UTF-8");

            // 5. 요청 본문 작성
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("mid", mid);
            requestBody.put("type", "partialRefund");
            requestBody.put("timestamp", timestamp);
            requestBody.put("clientIp", "127.0.0.1");  // TODO: 실제 클라이언트 IP 전달
            requestBody.put("hashData", hashData);
            requestBody.put("data", dataMap);

            HttpEntity<String> entity = new HttpEntity<>(objectMapper.writeValueAsString(requestBody), headers);

            log.debug("Calling Inicis refund API with mid={}, tid={}, amount={}", mid, request.pgPaymentId, request.refundAmount);

            // 6. 이니시스 환불 API 호출
            ResponseEntity<Map> response = restTemplate.postForEntity(
                    INICIS_REFUND_URL,
                    entity,
                    Map.class
            );

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                return parseRefundResponse(response.getBody(), request);
            } else {
                throw new RuntimeException("이니시스 환불 API 호출 실패: HTTP " + response.getStatusCode());
            }

        } catch (RestClientException e) {
            log.error("이니시스 API 호출 중 네트워크 오류", e);
            throw new RuntimeException("이니시스 환불 실패: " + e.getMessage(), e);
        } catch (Exception e) {
            log.error("InicisPG refund failed", e);
            throw new RuntimeException("이니시스 환불 실패", e);
        }
    }

    /**
     * 결제 전체취소 (이니시스 V2 API)
     * - 전체 금액 취소
     * - tid (결제 ID) 기반 취소
     * - SHA512 hashData 사용
     */
    @Override
    public PaymentTotalRefundResponse totalRefund(PaymentTotalRefundRequest request) {
        log.info("InicisPG totalRefund called for tid: {}", request.pgPaymentId);

        if (request.pgPaymentId == null || request.pgPaymentId.isEmpty()) {
            throw new IllegalArgumentException("결제 ID (tid)가 필요합니다.");
        }

        PaymentPgConfigService.PgConfigInfo config = pgConfigService.getConfig(PG_COMPANY);
        if (config == null) {
            throw new RuntimeException("이니시스 설정을 찾을 수 없습니다.");
        }

        try {
            // 1. 요청 파라미터 생성
            String timestamp = String.format("%014d", System.currentTimeMillis() / 1000);  // YYYYMMDDhhmmss
            String apiKey = config.getApiKey();
            String mid = config.getClientKey();

            // 2. data 객체 생성
            Map<String, String> dataMap = new HashMap<>();
            dataMap.put("tid", request.pgPaymentId);
            dataMap.put("msg", request.refundReason != null ? request.refundReason : "전체취소");

            String dataJson = objectMapper.writeValueAsString(dataMap);

            // 3. hashData 생성: SHA512(INIAPIKey + mid + type + timestamp + data)
            String hashTarget = apiKey + mid + "refund" + timestamp + dataJson;
            String hashData = generateSHA512(hashTarget);

            log.debug("Generated hashData for total refund request");

            // 4. HTTP 요청 헤더 설정
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("charset", "UTF-8");

            // 5. 요청 본문 작성
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("mid", mid);
            requestBody.put("type", "refund");
            requestBody.put("timestamp", timestamp);
            requestBody.put("clientIp", "127.0.0.1");  // TODO: 실제 클라이언트 IP 전달
            requestBody.put("hashData", hashData);
            requestBody.put("data", dataMap);

            HttpEntity<String> entity = new HttpEntity<>(objectMapper.writeValueAsString(requestBody), headers);

            log.debug("Calling Inicis totalRefund API with mid={}, tid={}", mid, request.pgPaymentId);

            // 6. 이니시스 전체취소 API 호출
            ResponseEntity<Map> response = restTemplate.postForEntity(
                    INICIS_TOTAL_REFUND_URL,
                    entity,
                    Map.class
            );

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                return parseTotalRefundResponse(response.getBody());
            } else {
                throw new RuntimeException("이니시스 전체취소 API 호출 실패: HTTP " + response.getStatusCode());
            }

        } catch (RestClientException e) {
            log.error("이니시스 API 호출 중 네트워크 오류", e);
            throw new RuntimeException("이니시스 전체취소 실패: " + e.getMessage(), e);
        } catch (Exception e) {
            log.error("InicisPG totalRefund failed", e);
            throw new RuntimeException("이니시스 전체취소 실패: " + e.getMessage(), e);
        }
    }

    /**
     * 이니시스 전체취소 API 응답 파싱
     */
    private PaymentTotalRefundResponse parseTotalRefundResponse(Map<String, Object> responseBody) {
        PaymentTotalRefundResponse response = new PaymentTotalRefundResponse();

        String resultCode = (String) responseBody.getOrDefault("resultCode", "");
        if ("00".equals(resultCode)) {
            // 성공 (V2 API는 "00")
            response.pgRefundId = (String) responseBody.getOrDefault("refundId", "TRTC-" + System.currentTimeMillis());
            response.resultCode = resultCode;
            response.resultMsg = (String) responseBody.getOrDefault("resultMsg", "전체취소 성공");
            response.cancelDate = (String) responseBody.getOrDefault("cancelDate", "");
            response.cancelTime = (String) responseBody.getOrDefault("cancelTime", "");

            log.info("InicisPG totalRefund success: resultCode={}, refundId={}", resultCode, response.pgRefundId);
        } else {
            // 실패
            response.pgRefundId = null;
            response.resultCode = resultCode;
            response.resultMsg = (String) responseBody.getOrDefault("resultMsg", "전체취소 실패");
            response.cancelDate = null;
            response.cancelTime = null;

            log.warn("InicisPG totalRefund failed: resultCode={}, resultMsg={}", resultCode, response.resultMsg);
        }

        return response;
    }

    /**
     * 이니시스 환불 API 응답 파싱
     */
    private PaymentRefundResponse parseRefundResponse(Map<String, Object> responseBody, PaymentRefundRequest request) {
        PaymentRefundResponse response = new PaymentRefundResponse();

        String resultCode = (String) responseBody.getOrDefault("resultCode", "");
        if ("00".equals(resultCode)) {
            // 성공 (V2 API는 "00")
            response.pgRefundId = (String) responseBody.getOrDefault("refundId", "PRTC-" + System.currentTimeMillis());
            response.resultCode = resultCode;
            response.resultMsg = (String) responseBody.getOrDefault("resultMsg", "부분환불 성공");
            response.refundAmount = request.refundAmount;

            log.info("InicisPG refund success: resultCode={}, refundId={}", resultCode, response.pgRefundId);
        } else {
            // 실패
            response.pgRefundId = null;
            response.resultCode = resultCode;
            response.resultMsg = (String) responseBody.getOrDefault("resultMsg", "환불 실패");
            response.refundAmount = 0L;

            log.warn("InicisPG refund failed: resultCode={}, resultMsg={}", resultCode, response.resultMsg);
        }

        return response;
    }

    @Override
    public String getCompanyName() {
        return PG_COMPANY;
    }

    /**
     * 망취소 (통신 장애 시 긴급 취소)
     * - 인증 후 10분 이내에만 가능
     * - 이니시스 V2 API 사용: https://iniapi.inicis.com/v2/pg/cancel
     */
    @Override
    public PaymentCancelResponse cancelTransaction(PaymentCancelRequest request) {
        log.info("InicisPG cancel transaction called for authToken");

        if (request.authToken == null || request.authToken.isEmpty()) {
            throw new IllegalArgumentException("인증 토큰이 필요합니다.");
        }

        PaymentPgConfigService.PgConfigInfo config = pgConfigService.getConfig(PG_COMPANY);
        if (config == null) {
            throw new RuntimeException("이니시스 설정을 찾을 수 없습니다.");
        }

        try {
            // 1. 요청 파라미터 생성
            long timestamp = System.currentTimeMillis();
            String signKey = config.getSignKey();
            String mid = config.getClientKey();

            // 2. signature, verification 생성 (16진수 형식)
            String signature = generateSHA256Hex(request.authToken + String.valueOf(timestamp));
            String verification = generateSHA256Hex(request.authToken + signKey + String.valueOf(timestamp));

            log.debug("Generated hash for cancel transaction");

            // 3. HTTP 요청 헤더 설정
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("charset", "UTF-8");

            // 4. 요청 본문 작성
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("mid", mid);
            requestBody.put("authToken", request.authToken);
            requestBody.put("timestamp", timestamp);
            requestBody.put("signature", signature);
            requestBody.put("verification", verification);
            requestBody.put("format", "JSON");
            requestBody.put("charset", "UTF-8");
            if (request.amount != null) {
                requestBody.put("price", request.amount);
            }

            HttpEntity<String> entity = new HttpEntity<>(objectMapper.writeValueAsString(requestBody), headers);

            log.debug("Calling Inicis cancel API with mid={}", mid);

            // 5. 이니시스 망취소 API 호출
            ResponseEntity<Map> response = restTemplate.postForEntity(
                    INICIS_CANCEL_URL,
                    entity,
                    Map.class
            );

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                return parseCancelResponse(response.getBody());
            } else {
                throw new RuntimeException("이니시스 망취소 API 호출 실패: HTTP " + response.getStatusCode());
            }

        } catch (RestClientException e) {
            log.error("이니시스 API 호출 중 네트워크 오류", e);
            throw new RuntimeException("이니시스 망취소 실패: " + e.getMessage(), e);
        } catch (Exception e) {
            log.error("InicisPG cancel transaction failed", e);
            throw new RuntimeException("이니시스 망취소 실패", e);
        }
    }

    /**
     * 이니시스 망취소 API 응답 파싱
     */
    private PaymentCancelResponse parseCancelResponse(Map<String, Object> responseBody) {
        PaymentCancelResponse response = new PaymentCancelResponse();

        String resultCode = (String) responseBody.getOrDefault("resultCode", "");
        if ("00".equals(resultCode)) {
            // 성공
            response.resultCode = resultCode;
            response.resultMsg = (String) responseBody.getOrDefault("resultMsg", "망취소 성공");
            response.tid = (String) responseBody.getOrDefault("tid", "CANCEL-" + System.currentTimeMillis());

            log.info("InicisPG cancel transaction success: resultCode={}, tid={}", resultCode, response.tid);
        } else {
            // 실패
            response.resultCode = resultCode;
            response.resultMsg = (String) responseBody.getOrDefault("resultMsg", "망취소 실패");
            response.tid = null;

            log.warn("InicisPG cancel transaction failed: resultCode={}, resultMsg={}", resultCode, response.resultMsg);
        }

        return response;
    }

    @Override
    public PaymentAuthRequestInfo getAuthRequestInfo(PaymentAuthRequest request) {
        log.info("InicisPG getAuthRequestInfo called");

        PaymentPgConfigService.PgConfigInfo config = pgConfigService.getConfig(PG_COMPANY);
        if (config == null) {
            throw new IllegalArgumentException("이니시스 설정을 찾을 수 없습니다.");
        }

        PaymentAuthRequestInfo info = new PaymentAuthRequestInfo();

        // 기본 정보
        info.moduleUrl = "https://stdpay.inicis.com/stdjs/INIStdPay.js";
        info.mid = config.getClientKey();  // MID
        info.oid = request.merchantId;
        info.price = request.paymentAmount;  // 최종 결제액
        info.goodName = request.goodName;
        info.buyerName = request.buyerName;
        info.buyerTel = formatPhoneNumber(request.buyerPhone);
        info.buyerEmail = request.buyerEmail;
        info.returnUrl = request.returnUrl;
        info.closeUrl = request.returnUrl.replace("/success", "/cancel");
        info.acceptmethod = "HPP(1):below1000";
        info.currency = "WON";
        info.version = "1.0";
        info.use_chkfake = "Y";
        info.gopaymethod = "";  // 빈 값: 모든 결제수단 표시

        // 타임스탬프
        info.timestamp = System.currentTimeMillis();

        // 해시 생성 (NVP 방식: 필드순서 유지, 마지막 & 생략, 공백 생략, 모두 16진수 형식)
        try {
            String signKey = config.getSignKey();
            // signature: SHA256(oid=value&price=value&timestamp=value) - Hex 형식
            String signaturePlainText = "oid=" + info.oid + "&price=" + info.price + "&timestamp=" + info.timestamp;
            info.signature = generateSHA256Hex(signaturePlainText);

            // verification: SHA256(oid=value&price=value&signKey=value&timestamp=value) - Hex 형식
            String verificationPlainText = "oid=" + info.oid + "&price=" + info.price + "&signKey=" + signKey + "&timestamp=" + info.timestamp;
            info.verification = generateSHA256Hex(verificationPlainText);

            // mKey: SHA256(signKey) - Hex 형식
            info.mKey = generateSHA256Hex(signKey);

            log.debug("Hash generated (Hex format) - signature plaintext: {}, verification plaintext: {}", signaturePlainText, verificationPlainText);
        } catch (NoSuchAlgorithmException e) {
            log.error("SHA256 generation failed", e);
            throw new RuntimeException("결제 서명 생성 실패", e);
        }

        log.debug("Auth request info generated for: {}", info.oid);
        return info;
    }

    /**
     * SHA256 해시 생성 (인증 단계용, Base64 형식)
     */
    private String generateSHA256(String input) throws NoSuchAlgorithmException {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(hash);
    }

    /**
     * SHA256 해시 생성 (16진수 형식, mKey용)
     */
    private String generateSHA256Hex(String input) throws NoSuchAlgorithmException {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));

        // 16진수 문자열로 변환
        StringBuilder hexString = new StringBuilder();
        for (byte b : hash) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) {
                hexString.append('0');
            }
            hexString.append(hex);
        }
        return hexString.toString();
    }

    /**
     * SHA512 해시 생성 (V2 API 환불용)
     * - 16진수 문자열로 반환
     */
    private String generateSHA512(String input) throws NoSuchAlgorithmException {
        MessageDigest digest = MessageDigest.getInstance("SHA-512");
        byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));

        // 16진수 문자열로 변환
        StringBuilder hexString = new StringBuilder();
        for (byte b : hash) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) {
                hexString.append('0');
            }
            hexString.append(hex);
        }
        return hexString.toString();
    }

    /**
     * 전화번호 포맷팅 (숫자와 "-"만 허용)
     */
    private String formatPhoneNumber(String phoneNumber) {
        if (phoneNumber == null) {
            return null;
        }
        // 숫자와 "-"만 유지
        return phoneNumber.replaceAll("[^0-9-]", "");
    }
}
