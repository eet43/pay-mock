package com.payment.api.app.repository.payment;

import com.payment.api.app.entity.PaymentApprovalLog;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 결제 승인 로그 Mapper
 */
@Mapper
public interface PaymentApprovalLogMapper {

    /**
     * 결제 승인 로그 저장
     */
    @Insert("INSERT INTO payment_approval_logs (payment_id, request_data, response_data, success, created_at) " +
            "VALUES (#{paymentId}, #{requestData}, #{responseData}, #{success}, CURRENT_TIMESTAMP)")
    void insertApprovalLog(PaymentApprovalLog log);

    /**
     * 특정 결제의 승인 로그 조회
     */
    @Select("SELECT * FROM payment_approval_logs WHERE payment_id = #{paymentId} ORDER BY created_at DESC")
    List<PaymentApprovalLog> selectByPaymentId(Long paymentId);
}
