'use client'

import { useEffect } from 'react'
import { useAuthStore } from '@/app/lib/store/authStore'
import { getMember } from '@/app/lib/api/auth'

/**
 * 인증 상태를 초기화하는 Provider 컴포넌트
 *
 * 역할:
 * 1. 페이지 로드 시 자동으로 회원 정보 조회
 * 2. 쿠키가 유효한 경우 authStore에 동기화
 * 3. 쿠키가 만료되었으면 로그인 상태 초기화
 *
 * 쿠키 동작 방식:
 * - Backend: Spring Session이 Redis에 JSESSIONID 저장
 * - Frontend: fetch with credentials: 'include'로 쿠키 자동 전송
 * - 새로고침: 브라우저가 저장된 쿠키를 자동으로 요청에 포함
 * - 유효성: Backend에서 세션 검증 후 회원정보 반환
 */
export function AuthProvider({ children }: { children: React.ReactNode }) {
  const member = useAuthStore((state) => state.member)
  const setMember = useAuthStore((state) => state.setMember)
  const setLoading = useAuthStore((state) => state.setLoading)
  const setError = useAuthStore((state) => state.setError)

  /**
   * 페이지 로드 시 세션 확인
   *
   * 흐름:
   * 1. 쿠키가 있으면 Frontend에서도 쿠키 자동 포함 (credentials: 'include')
   * 2. Backend에서 세션 검증
   * 3. 유효하면 회원정보 반환
   * 4. authStore에 저장 → Header 업데이트
   *
   * 새로고침 시:
   * - 브라우저가 JSESSIONID 쿠키 자동 전송
   * - getMember() 호출로 회원정보 복구
   * - authStore 동기화로 UI 즉시 업데이트
   */
  useEffect(() => {
    // 이미 회원정보가 있으면 스킵 (로그인 직후)
    if (member) {
      return
    }

    const initializeAuth = async () => {
      try {
        setLoading(true)
        const memberData = await getMember()
        setMember(memberData)
        setError(null)
      } catch (error) {
        // 세션 만료 또는 로그인하지 않은 상태
        // console에 출력하지 않음 (정상 동작)
        setMember(null)
        setError(null) // 에러 상태도 초기화 (자동 로그인 시도 실패는 에러 아님)
      } finally {
        setLoading(false)
      }
    }

    initializeAuth()
  }, []) // mount 시 1회만 실행

  // children 렌더링
  return <>{children}</>
}
