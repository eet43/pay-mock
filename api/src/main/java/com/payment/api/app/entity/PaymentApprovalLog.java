package com.payment.api.app.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 결제 승인 로그 (PG사 승인 요청/응답 기록)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentApprovalLog {
    private Long logId;
    private Long paymentId;
    private String requestData;    // JSON 형식의 요청 데이터
    private String responseData;   // JSON 형식의 응답 데이터
    private Boolean success;       // 승인 성공 여부
    private LocalDateTime createdAt;
}
