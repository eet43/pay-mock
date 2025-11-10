package com.payment.api.app.repository.payment;

import com.payment.api.app.entity.PaymentCancelLog;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 결제 취소 로그 Mapper
 */
@Mapper
public interface PaymentCancelLogMapper {

    /**
     * 결제 취소 로그 저장
     */
    @Insert("INSERT INTO payment_cancel_logs (payment_id, cancel_type, request_data, response_data, success, created_at) " +
            "VALUES (#{paymentId}, #{cancelType}, #{requestData}, #{responseData}, #{success}, CURRENT_TIMESTAMP)")
    void insertCancelLog(PaymentCancelLog log);

    /**
     * 특정 결제의 취소 로그 조회
     */
    @Select("SELECT * FROM payment_cancel_logs WHERE payment_id = #{paymentId} ORDER BY created_at DESC")
    List<PaymentCancelLog> selectByPaymentId(Long paymentId);
}
