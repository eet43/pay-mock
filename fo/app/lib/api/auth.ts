/**
 * API Base URL
 */
const API_BASE_URL = process.env.NEXT_PUBLIC_API_BASE_URL || 'http://localhost:8080/api'

/**
 * API 응답 타입
 */
interface ApiResponse<T> {
  timestamp?: string
  code: string
  message: string
  payload: T | null
}

/**
 * 회원 정보 타입
 */
export interface Member {
  memberId: number
  email: string
  name: string
  phone?: string
  address?: string
  pointBalance?: number
}

/**
 * 회원가입 요청 타입
 */
export interface SignupRequest {
  email: string
  password: string
  name: string
  phone: string
  address?: string
}

/**
 * 로그인 요청 타입
 */
export interface LoginRequest {
  email: string
  password: string
}

/**
 * 회원정보 수정 요청 타입
 */
export interface MemberUpdateRequest {
  name: string
  phone: string
  address?: string
}

/**
 * API 에러 처리
 */
class ApiError extends Error {
  constructor(
    public statusCode: number,
    public code: string,
    message: string
  ) {
    super(message)
    this.name = 'ApiError'
  }
}

/**
 * API 요청 함수
 */
export async function apiRequest<T>(
  endpoint: string,
  options?: RequestInit
): Promise<T> {
  const url = `${API_BASE_URL}${endpoint}`

  try {
    const response = await fetch(url, {
      ...options,
      credentials: 'include', // 쿠키와 세션 정보 포함
      headers: {
        'Content-Type': 'application/json',
        ...options?.headers,
      },
    })

    const data: ApiResponse<T> = await response.json()

    if (!response.ok) {
      throw new ApiError(
        response.status,
        data.code,
        data.message
      )
    }

    return data.payload as T
  } catch (error) {
    if (error instanceof ApiError) {
      throw error
    }
    throw new Error(
      `API 요청 실패: ${error instanceof Error ? error.message : '알 수 없는 오류'}`
    )
  }
}

/**
 * 회원가입
 */
export async function signup(data: SignupRequest): Promise<Member> {
  return apiRequest<Member>('/auth/signup', {
    method: 'POST',
    body: JSON.stringify(data),
  })
}

/**
 * 로그인
 */
export async function login(data: LoginRequest): Promise<Member> {
  return apiRequest<Member>('/auth/login', {
    method: 'POST',
    body: JSON.stringify(data),
  })
}

/**
 * 로그아웃
 */
export async function logout(): Promise<void> {
  await apiRequest('/auth/logout', {
    method: 'POST',
  })
}

/**
 * 회원 정보 조회
 */
export async function getMember(): Promise<Member> {
  return apiRequest<Member>('/members', {
    method: 'GET',
  })
}

/**
 * 회원 정보 수정
 */
export async function updateMember(data: MemberUpdateRequest): Promise<Member> {
  return apiRequest<Member>('/members', {
    method: 'PUT',
    body: JSON.stringify(data),
  })
}

export { ApiError }
