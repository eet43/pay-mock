package com.payment.api.app.repository.cart;

import com.payment.api.app.entity.Cart;
import org.apache.ibatis.annotations.Mapper;

/**
 * 장바구니 Mapper
 */
@Mapper
public interface CartMapper {

    /**
     * 회원 ID로 장바구니 조회
     * @param memberId 회원 ID
     * @return 장바구니
     */
    Cart selectByMemberId(Long memberId);

    /**
     * 세션 ID로 장바구니 조회
     * @param sessionId 세션 ID
     * @return 장바구니
     */
    Cart selectBySessionId(String sessionId);

    /**
     * 장바구니 ID로 조회
     * @param cartId 장바구니 ID
     * @return 장바구니
     */
    Cart selectById(Long cartId);

    /**
     * 장바구니 생성
     * @param cart 장바구니
     */
    void insert(Cart cart);

    /**
     * 장바구니 수정
     * @param cart 장바구니
     */
    void update(Cart cart);

    /**
     * 장바구니 삭제
     * @param cartId 장바구니 ID
     */
    void delete(Long cartId);
}
