package com.payment.api.app.dto.response.order;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.apache.ibatis.type.Alias;

import java.io.Serializable;

/**
 * 배송지 정보 응답 DTO
 */
@Alias("ShippingInfoResponse")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShippingInfoResponse implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "수령인 이름", example = "김수신")
    private String shippingName;

    @Schema(description = "수령인 전화번호", example = "010-9876-5432")
    private String shippingPhone;

    @Schema(description = "배송지 주소", example = "서울시 송파구 올림픽로")
    private String shippingAddress;
}
