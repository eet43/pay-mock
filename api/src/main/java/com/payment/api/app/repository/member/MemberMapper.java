package com.payment.api.app.repository.member;

import com.payment.api.app.entity.Member;
import org.apache.ibatis.annotations.Mapper;

import java.util.Optional;

/**
 * Member 조회 Mapper (ReadOnly)
 */
@Mapper
public interface MemberMapper {

    /**
     * 이메일로 회원 조회
     */
    Optional<Member> selectByEmail(String email);

    /**
     * 회원 ID로 회원 조회
     */
    Optional<Member> selectById(Long memberId);

    /**
     * 이메일 중복 확인
     */
    boolean existsByEmail(String email);
}
