package com.payment.api.app.repository.payment;

import com.payment.api.app.entity.PaymentAuthLog;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 결제 인증 로그 Mapper
 */
@Mapper
public interface PaymentAuthLogMapper {

    /**
     * 결제 인증 로그 저장
     */
    @Insert("INSERT INTO payment_auth_logs (order_id, pg_provider, request_data, response_data, success, created_at) " +
            "VALUES (#{orderId}, #{pgProvider}, #{requestData}, #{responseData}, #{success}, CURRENT_TIMESTAMP)")
    void insertAuthLog(PaymentAuthLog log);

    /**
     * 특정 주문의 인증 로그 조회
     */
    @Select("SELECT * FROM payment_auth_logs WHERE order_id = #{orderId} ORDER BY created_at DESC")
    List<PaymentAuthLog> selectByOrderId(Long orderId);
}
