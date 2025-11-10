import { apiRequest } from './auth'

/**
 * 적립금 정보 응답
 */
export interface PointsResponse {
  memberId: number
  balance: number
  updatedAt: string
}

/**
 * 적립금 히스토리 항목
 */
export interface PointHistory {
  historyId: number
  memberId: number
  amount: number
  type: 'EARN' | 'USE' | 'REFUND'
  description: string
  createdAt: string
}

/**
 * 적립금 히스토리 목록 응답
 */
export interface PointHistoryListResponse {
  histories: PointHistory[]
  totalCount: number
  page: number
  size: number
  totalPages: number
}

/**
 * 적립금 잔액 조회
 * @returns 적립금 정보
 */
export async function getBalance(): Promise<PointsResponse> {
  return apiRequest<PointsResponse>('/points', {
    method: 'GET',
  })
}

/**
 * 사용 가능한 적립금 조회
 * @returns 사용 가능한 적립금 액수
 */
export async function getAvailableAmount(): Promise<{ availableAmount: number }> {
  return apiRequest<{ availableAmount: number }>('/points/available', {
    method: 'GET',
  })
}

/**
 * 적립금 히스토리 조회
 * @param page 페이지 번호 (0-based)
 * @param size 페이지당 아이템 수
 * @param type 이력 유형 (ALL, EARN, USE, REFUND)
 * @returns 적립금 히스토리 목록
 */
export async function getHistory(
  page: number = 0,
  size: number = 20,
  type: 'ALL' | 'EARN' | 'USE' | 'REFUND' = 'ALL'
): Promise<PointHistoryListResponse> {
  return apiRequest<PointHistoryListResponse>(
    `/points/history?page=${page}&size=${size}&type=${type}`,
    {
      method: 'GET',
    }
  )
}
