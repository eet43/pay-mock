'use client'

import { useEffect, useState } from 'react'
import {
  PointsResponse,
  PointHistory,
  getBalance,
  getHistory,
} from '@/app/lib/api/points'

/**
 * 마이페이지 적립금 히스토리 컴포넌트
 */
export default function PointsHistory() {
  const [balance, setBalance] = useState<PointsResponse | null>(null)
  const [histories, setHistories] = useState<PointHistory[]>([])
  const [totalCount, setTotalCount] = useState(0)
  const [page, setPage] = useState(0)
  const [typeFilter, setTypeFilter] = useState<'ALL' | 'EARN' | 'USE' | 'REFUND'>(
    'ALL'
  )
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const pageSize = 10

  // 적립금 정보 및 히스토리 조회
  useEffect(() => {
    const fetchPointsData = async () => {
      try {
        setIsLoading(true)
        setError(null)

        // 병렬로 조회
        const [balanceData, historyData] = await Promise.all([
          getBalance(),
          getHistory(page, pageSize, typeFilter),
        ])

        setBalance(balanceData)
        setHistories(historyData.histories)
        setTotalCount(historyData.totalCount)
      } catch (err) {
        const errorMessage =
          err instanceof Error
            ? err.message
            : '적립금 정보를 불러올 수 없습니다.'
        setError(errorMessage)
        console.error('Failed to fetch points:', err)
      } finally {
        setIsLoading(false)
      }
    }

    fetchPointsData()
  }, [page, typeFilter])

  const totalPages = Math.ceil(totalCount / pageSize)

  const getTypeLabel = (type: string) => {
    switch (type) {
      case 'EARN':
        return '적립'
      case 'USE':
        return '사용'
      case 'REFUND':
        return '환불'
      default:
        return type
    }
  }

  const getTypeColor = (type: string) => {
    switch (type) {
      case 'EARN':
        return 'bg-green-100 text-green-800'
      case 'USE':
        return 'bg-red-100 text-red-800'
      case 'REFUND':
        return 'bg-blue-100 text-blue-800'
      default:
        return 'bg-gray-100 text-gray-800'
    }
  }

  const getAmountColor = (type: string) => {
    switch (type) {
      case 'EARN':
        return 'text-green-600'
      case 'USE':
        return 'text-red-600'
      case 'REFUND':
        return 'text-blue-600'
      default:
        return 'text-gray-600'
    }
  }

  if (isLoading && !balance) {
    return (
      <div className="flex justify-center items-center py-12">
        <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-blue-500"></div>
        <span className="ml-3 text-gray-600">적립금 정보를 불러오는 중...</span>
      </div>
    )
  }

  if (error) {
    return (
      <div className="bg-red-50 border border-red-200 rounded-lg p-4 text-red-600">
        {error}
      </div>
    )
  }

  return (
    <div className="space-y-6">
      {/* 적립금 잔액 카드 */}
      {balance && (
        <div className="bg-gradient-to-r from-blue-500 to-blue-600 text-white rounded-lg p-6">
          <div className="flex items-end justify-between">
            <div>
              <p className="text-blue-100 text-sm mb-2">보유 적립금</p>
              <p className="text-4xl font-bold">
                {balance.balance.toLocaleString()}
              </p>
              <p className="text-blue-100 text-sm mt-1">원</p>
            </div>
            <div className="text-right">
              <p className="text-blue-100 text-sm mb-2">마지막 업데이트</p>
              <p className="text-lg font-semibold">
                {new Date(balance.updatedAt).toLocaleDateString('ko-KR')}
              </p>
            </div>
          </div>
        </div>
      )}

      {/* 필터 탭 */}
      <div className="flex gap-2 border-b border-gray-200 pb-4">
        {(['ALL', 'EARN', 'USE', 'REFUND'] as const).map((type) => (
          <button
            key={type}
            onClick={() => {
              setTypeFilter(type)
              setPage(0)
            }}
            className={`px-4 py-2 font-medium text-sm rounded-lg transition-colors ${
              typeFilter === type
                ? 'bg-blue-600 text-white'
                : 'border border-gray-300 text-gray-700 hover:bg-gray-50'
            }`}
          >
            {type === 'ALL'
              ? '전체'
              : type === 'EARN'
                ? '적립'
                : type === 'USE'
                  ? '사용'
                  : '환불'}
          </button>
        ))}
      </div>

      {/* 히스토리 목록 */}
      {histories.length === 0 ? (
        <div className="text-center py-8">
          <p className="text-gray-500">히스토리가 없습니다.</p>
        </div>
      ) : (
        <div className="space-y-3">
          {histories.map((history) => (
            <div
              key={history.historyId}
              className="border border-gray-200 rounded-lg p-4 flex items-center justify-between hover:bg-gray-50 transition-colors"
            >
              <div className="flex-1">
                <div className="flex items-center gap-3 mb-1">
                  <span
                    className={`px-3 py-1 text-xs font-semibold rounded ${getTypeColor(history.type)}`}
                  >
                    {getTypeLabel(history.type)}
                  </span>
                  <span className="text-sm font-medium text-gray-900">
                    {history.description}
                  </span>
                </div>
                <p className="text-xs text-gray-500">
                  {new Date(history.createdAt).toLocaleString('ko-KR')}
                </p>
              </div>

              <div className="text-right">
                <p className={`text-lg font-bold ${getAmountColor(history.type)}`}>
                  {history.type === 'USE' || history.type === 'REFUND'
                    ? history.type === 'REFUND'
                      ? '+' + history.amount.toLocaleString()
                      : '-' + history.amount.toLocaleString()
                    : '+' + history.amount.toLocaleString()}
                </p>
                <p className="text-xs text-gray-500">원</p>
              </div>
            </div>
          ))}
        </div>
      )}

      {/* 페이징 */}
      {totalPages > 1 && (
        <div className="flex justify-center items-center gap-2 mt-6">
          <button
            onClick={() => setPage(Math.max(0, page - 1))}
            disabled={page === 0}
            className="px-3 py-2 border border-gray-300 rounded-lg text-gray-700 hover:bg-gray-50 disabled:opacity-50 disabled:cursor-not-allowed transition-colors"
          >
            이전
          </button>

          {Array.from({ length: Math.min(5, totalPages) }).map((_, i) => {
            const pageNum = page + i
            return (
              <button
                key={pageNum}
                onClick={() => setPage(pageNum)}
                className={`px-3 py-2 rounded-lg font-medium transition-colors ${
                  page === pageNum
                    ? 'bg-blue-600 text-white'
                    : 'border border-gray-300 text-gray-700 hover:bg-gray-50'
                }`}
              >
                {pageNum + 1}
              </button>
            )
          })}

          <button
            onClick={() => setPage(Math.min(totalPages - 1, page + 1))}
            disabled={page === totalPages - 1}
            className="px-3 py-2 border border-gray-300 rounded-lg text-gray-700 hover:bg-gray-50 disabled:opacity-50 disabled:cursor-not-allowed transition-colors"
          >
            다음
          </button>
        </div>
      )}
    </div>
  )
}
