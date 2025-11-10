package com.payment.api.app.repository.member;

import com.payment.api.app.entity.Member;
import org.apache.ibatis.annotations.Mapper;

/**
 * Member 등록/수정/삭제 Mapper (Read/Write)
 */
@Mapper
public interface MemberTrxMapper {

    /**
     * 회원 등록
     */
    int insertMember(Member member);

    /**
     * 회원 수정
     */
    int updateMember(Member member);

    /**
     * 회원 삭제
     */
    int deleteMember(Long memberId);
}
