package com.payment.api.app.service.payment.gateway;

/**
 * 결제 게이트웨이 전략 인터페이스
 * - PG사별 결제 처리를 추상화
 * - 이니시스, 토스페이 등 구현체로 확장 가능
 */
public interface PaymentGateway {

    /**
     * 결제 승인 (인증 후)
     * @param request 승인 요청
     * @return 승인 응답
     */
    PaymentApprovalResponse approve(PaymentApprovalRequest request);

    /**
     * 결제 환불 (부분취소)
     * @param request 환불 요청
     * @return 환불 응답
     */
    PaymentRefundResponse refund(PaymentRefundRequest request);

    /**
     * 결제 전체취소
     * @param request 전체취소 요청
     * @return 전체취소 응답
     */
    PaymentTotalRefundResponse totalRefund(PaymentTotalRefundRequest request);

    /**
     * PG사명 반환
     * @return PG사명 (INICIS, TOSS_PAY)
     */
    String getCompanyName();

    /**
     * 망취소 (통신 장애 시)
     * @param request 망취소 요청
     * @return 망취소 응답
     */
    PaymentCancelResponse cancelTransaction(PaymentCancelRequest request);

    /**
     * 결제 인증 요청 정보 생성
     * @param request 결제 준비 요청
     * @return 인증 요청 정보
     */
    PaymentAuthRequestInfo getAuthRequestInfo(PaymentAuthRequest request);

    /**
     * 승인 응답
     */
    class PaymentApprovalResponse {
        public String pgPaymentId;           // PG사 결제 ID (tid)
        public String transactionId;         // 거래 ID
        public String resultCode;            // 결과 코드 ("0000": 성공)
        public String resultMsg;             // 결과 메시지
        public Long approvedAmount;          // 승인액
        public String receiptUrl;            // 영수증 URL
        public String paymentMethod;         // 결제 수단
        public String applDate;              // 승인 일자 (YYYYMMDD)
        public String applTime;              // 승인 시간 (hhmmss)
    }

    /**
     * 승인 요청
     */
    class PaymentApprovalRequest {
        public String authToken;             // 인증 토큰
        public String authUrl;               // 이니시스 승인요청 URL (인증 결과에서 수신)
        public String merchantId;            // 상점 ID
        public Long amount;                  // 결제액
        public String orderId;               // 주문번호
        public String buyerName;             // 구매자명
        public String buyerEmail;            // 구매자 이메일
        public String buyerPhone;            // 구매자 전화번호
    }

    /**
     * 환불 응답
     */
    class PaymentRefundResponse {
        public String pgRefundId;            // PG사 환불 ID
        public String resultCode;            // 결과 코드
        public String resultMsg;             // 결과 메시지
        public Long refundAmount;            // 환불액
    }

    /**
     * 환불 요청
     */
    class PaymentRefundRequest {
        public String pgPaymentId;           // PG사 결제 ID (tid)
        public Long refundAmount;            // 환불액
        public String refundReason;          // 환불 사유
        public Long confirmPrice;            // 원거래 승인액 (INICIS 부분환불 API 필수)
    }

    /**
     * 전체취소 응답
     */
    class PaymentTotalRefundResponse {
        public String pgRefundId;            // PG사 환불 ID
        public String resultCode;            // 결과 코드
        public String resultMsg;             // 결과 메시지
        public String cancelDate;            // 취소 일자 (YYYYMMDD)
        public String cancelTime;            // 취소 시간 (hhmmss)
    }

    /**
     * 전체취소 요청
     */
    class PaymentTotalRefundRequest {
        public String pgPaymentId;           // PG사 결제 ID (tid)
        public String refundReason;          // 환불 사유
    }

    /**
     * 망취소 응답
     */
    class PaymentCancelResponse {
        public String resultCode;            // 결과 코드
        public String resultMsg;             // 결과 메시지
        public String tid;                   // 거래 ID
    }

    /**
     * 망취소 요청
     */
    class PaymentCancelRequest {
        public String authToken;             // 인증 토큰
        public String merchantId;            // 상점 ID
        public Long amount;                  // 결제액
    }

    /**
     * 결제 인증 요청 정보
     */
    class PaymentAuthRequestInfo {
        public String moduleUrl;             // 결제 모듈 URL (이니시스 JS URL)
        public String mid;                   // 상점 ID
        public String oid;                   // 주문번호
        public Long price;                   // 결제액
        public String goodName;              // 상품명
        public String buyerName;             // 구매자명
        public String buyerTel;              // 구매자 전화번호
        public String buyerEmail;            // 구매자 이메일
        public String returnUrl;             // 결과 수신 URL
        public String closeUrl;              // 종료 URL
        public String signature;             // 서명 (해시)
        public String verification;          // 검증 (해시)
        public String mKey;                  // 상점 인증 키 (해시)
        public Long timestamp;               // 타임스탬프
        public String version;               // 버전
        public String use_chkfake;           // PC결제 보안 여부
        public String currency;              // 통화
        public String gopaymethod;           // 지불 수단
        public String acceptmethod;          // IDC 센터 코드
    }

    /**
     * 결제 인증 요청
     */
    class PaymentAuthRequest {
        public Long totalAmount;             // 상품 총액
        public Long pointAmount;             // 사용 적립금
        public Long paymentAmount;           // 최종 결제액
        public String merchantId;            // 상점 ID / 주문번호
        public String goodName;              // 상품명
        public String buyerName;             // 구매자명
        public String buyerEmail;            // 구매자 이메일
        public String buyerPhone;            // 구매자 전화번호
        public String returnUrl;             // 결과 수신 URL
    }
}
