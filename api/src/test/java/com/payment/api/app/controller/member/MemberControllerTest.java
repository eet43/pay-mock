package com.payment.api.app.controller.member;

import com.payment.api.app.common.Response;
import com.payment.api.app.dto.request.member.MemberRequest;
import com.payment.api.app.dto.response.member.MemberResponse;
import com.payment.api.app.service.member.MemberService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * MemberController 단위 테스트
 */
@ExtendWith(MockitoExtension.class)
class MemberControllerTest {

    @Mock
    private MemberService memberService;

    @InjectMocks
    private MemberController memberController;

    private MemberResponse testMemberResponse;
    private MemberRequest testMemberRequest;

    @BeforeEach
    void setUp() {
        // Test data 초기화
        testMemberResponse = MemberResponse.builder()
                .memberId(1L)
                .email("test@example.com")
                .name("테스트사용자")
                .phone("010-1234-5678")
                .address("서울시 강남구")
                .pointBalance(100_000_000L)
                .build();

        testMemberRequest = MemberRequest.builder()
                .name("수정된이름")
                .phone("010-9876-5432")
                .address("서울시 서초구")
                .build();
    }

    /**
     * TC-1: 회원 정보 조회 성공 테스트
     */
    @Test
    void testGetMemberSuccess() {
        // Given
        when(memberService.getMember()).thenReturn(testMemberResponse);

        // When
        ResponseEntity<Response<MemberResponse>> response = memberController.getMember();

        // Then
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("회원 정보 조회 완료", response.getBody().getMessage());
        assertEquals(testMemberResponse, response.getBody().getPayload());

        // Verify
        verify(memberService, times(1)).getMember();
    }

    /**
     * TC-2: 회원 정보 조회 실패 테스트 (회원 없음)
     */
    @Test
    void testGetMemberNotFound() {
        // Given
        when(memberService.getMember())
                .thenThrow(new IllegalArgumentException("회원을 찾을 수 없습니다."));

        // When
        ResponseEntity<Response<MemberResponse>> response = memberController.getMember();

        // Then
        assertNotNull(response);
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("회원을 찾을 수 없습니다.", response.getBody().getMessage());
        assertEquals("E2001", response.getBody().getCode());

        // Verify
        verify(memberService, times(1)).getMember();
    }

    /**
     * TC-3: 회원 정보 수정 성공 테스트
     */
    @Test
    void testUpdateMemberSuccess() {
        // Given
        MemberResponse updatedMemberResponse = MemberResponse.builder()
                .memberId(1L)
                .email("test@example.com")
                .name("수정된이름")
                .phone("010-9876-5432")
                .address("서울시 서초구")
                .pointBalance(100_000_000L)
                .build();

        when(memberService.updateMember(testMemberRequest))
                .thenReturn(updatedMemberResponse);

        // When
        ResponseEntity<Response<MemberResponse>> response = memberController.updateMember(testMemberRequest);

        // Then
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("회원 정보 수정 완료", response.getBody().getMessage());
        assertEquals(updatedMemberResponse, response.getBody().getPayload());
        assertEquals("수정된이름", response.getBody().getPayload().getName());
        assertEquals("010-9876-5432", response.getBody().getPayload().getPhone());

        // Verify
        verify(memberService, times(1)).updateMember(testMemberRequest);
    }

    /**
     * TC-4: 회원 정보 수정 실패 테스트 (유효하지 않은 입력)
     */
    @Test
    void testUpdateMemberBadRequest() {
        // Given
        when(memberService.updateMember(testMemberRequest))
                .thenThrow(new IllegalArgumentException("회원 정보 수정에 실패했습니다."));

        // When
        ResponseEntity<Response<MemberResponse>> response = memberController.updateMember(testMemberRequest);

        // Then
        assertNotNull(response);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("회원 정보 수정에 실패했습니다.", response.getBody().getMessage());
        assertEquals("E2002", response.getBody().getCode());

        // Verify
        verify(memberService, times(1)).updateMember(testMemberRequest);
    }
}
