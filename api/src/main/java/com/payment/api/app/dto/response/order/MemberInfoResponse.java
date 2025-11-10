package com.payment.api.app.dto.response.order;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.apache.ibatis.type.Alias;

import java.io.Serializable;

/**
 * 회원 정보 응답 DTO
 * 주문서에서 주문자 정보 표시용
 */
@Alias("MemberInfoResponse")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MemberInfoResponse implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "회원 ID", example = "1")
    private Long memberId;

    @Schema(description = "회원 이름", example = "홍길동")
    private String name;

    @Schema(description = "회원 전화번호", example = "010-1234-5678")
    private String phone;

    @Schema(description = "회원 주소", example = "서울시 강남구 테헤란로")
    private String address;
}
