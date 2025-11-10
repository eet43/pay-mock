'use client'

import { useEffect, useState, useImperativeHandle, forwardRef } from 'react'
import Link from 'next/link'
import Image from 'next/image'
import { OrderResponse, getOrders } from '@/app/lib/api/order'

interface OrderListProps {
  onCancelClick?: (order: OrderResponse) => void
}

export interface OrderListRef {
  refetch: () => Promise<void>
}

/**
 * 마이페이지 주문 목록 컴포넌트
 * - refetch() 메서드로 주문 목록 새로고침 가능
 */
const OrderList = forwardRef<OrderListRef, OrderListProps>(
  ({ onCancelClick }, ref) => {
    const [orders, setOrders] = useState<OrderResponse[]>([])
    const [totalCount, setTotalCount] = useState(0)
    const [page, setPage] = useState(0)
    const [isLoading, setIsLoading] = useState(true)
    const [error, setError] = useState<string | null>(null)

    const pageSize = 10

    // 주문 목록 조회 함수
    const fetchOrders = async (pageNum: number = page) => {
      try {
        setIsLoading(true)
        setError(null)

        const response = await getOrders(pageNum, pageSize)
        setOrders(response.orders)
        setTotalCount(response.totalCount)
      } catch (err) {
        const errorMessage =
          err instanceof Error
            ? err.message
            : '주문 목록을 불러올 수 없습니다.'
        setError(errorMessage)
        console.error('Failed to fetch orders:', err)
      } finally {
        setIsLoading(false)
      }
    }

    // ✅ refetch 메서드 노출 (부분취소 후 호출용)
    useImperativeHandle(ref, () => ({
      refetch: async () => {
        console.log('🔴 OrderList refetch called')
        await fetchOrders(0) // 항상 첫 페이지부터 다시 로드
      },
    }), [])

    // 주문 목록 조회
    useEffect(() => {
      fetchOrders(page)
    }, [page])

  const totalPages = Math.ceil(totalCount / pageSize)

  if (isLoading) {
    return (
      <div className="flex justify-center items-center py-12">
        <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-blue-500"></div>
        <span className="ml-3 text-gray-600">주문 목록을 불러오는 중...</span>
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

  if (orders?.length === 0) {
    return (
      <div className="text-center py-12">
        <svg
          className="mx-auto h-12 w-12 text-gray-400 mb-4"
          fill="none"
          stroke="currentColor"
          viewBox="0 0 24 24"
        >
          <path
            strokeLinecap="round"
            strokeLinejoin="round"
            strokeWidth={2}
            d="M16 11V7a4 4 0 00-8 0v4M5 9h14l1 12H4L5 9z"
          />
        </svg>
        <h3 className="text-lg font-medium text-gray-900 mb-2">
          주문 내역이 없습니다
        </h3>
        <p className="text-gray-600 mb-6">아직 주문한 상품이 없습니다.</p>
        <Link
          href="/"
          className="inline-block bg-blue-600 text-white px-6 py-2 rounded-lg hover:bg-blue-700 transition-colors"
        >
          계속 쇼핑하기
        </Link>
      </div>
    )
  }

  return (
    <div className="space-y-6">
      {/* 주문 목록 */}
      {orders?.map((order) => (
        <div
          key={order.orderId}
          className="border border-gray-200 rounded-lg overflow-hidden hover:border-gray-300 transition-colors"
        >
          {/* 주문 헤더 */}
          <div className="bg-gray-50 px-6 py-4 border-b border-gray-200">
            <div className="flex justify-between items-start">
              <div>
                <p className="text-sm text-gray-600">주문번호</p>
                <p className="text-lg font-semibold text-gray-900">
                  {order.orderNumber}
                </p>
              </div>
              <div className="text-right">
                <p className="text-sm text-gray-600">주문일시</p>
                <p className="text-gray-900 font-medium">
                  {new Date(order.createdAt).toLocaleDateString('ko-KR')}
                </p>
              </div>
              <div className="text-right">
                <p className="text-sm text-gray-600">상태</p>
                <p className="text-gray-900 font-medium">
                  {order.orderStatus === 'COMPLETED' ? '완료' : order.orderStatus}
                </p>
              </div>
            </div>
          </div>

          {/* 주문 상품 목록 */}
          <div className="divide-y divide-gray-200">
            {order.items.map((item) => (
              <div key={item.productId} className="px-6 py-4 flex gap-4">
                {/* 상품 이미지 */}
                <div className="flex-shrink-0">
                  <div className="relative w-20 h-20 bg-gray-100 rounded overflow-hidden">
                    {item.imageUrl ? (
                      <Image
                        src={item.imageUrl}
                        alt={item.productName}
                        fill
                        className="object-cover"
                      />
                    ) : (
                      <div className="w-full h-full flex items-center justify-center text-gray-400">
                        <svg
                          className="w-6 h-6"
                          fill="none"
                          stroke="currentColor"
                          viewBox="0 0 24 24"
                        >
                          <path
                            strokeLinecap="round"
                            strokeLinejoin="round"
                            strokeWidth={2}
                            d="M4 16l4.586-4.586a2 2 0 012.828 0L16 16m-2-2l1.586-1.586a2 2 0 012.828 0L20 14m-6-6h.01M6 20h12a2 2 0 002-2V6a2 2 0 00-2-2H6a2 2 0 00-2 2v12a2 2 0 002 2z"
                          />
                        </svg>
                      </div>
                    )}
                  </div>
                </div>

                {/* 상품 정보 */}
                <div className="flex-1 min-w-0">
                  <h4 className="text-sm font-semibold text-gray-900 mb-1">
                    {item.productName}
                  </h4>
                  <p className="text-sm text-gray-600">
                    {item.price.toLocaleString()}원 × {item.quantity}개 ={' '}
                    <span className="font-medium">
                      {item.totalPrice.toLocaleString()}원
                    </span>
                  </p>

                  {/* 아이템 상태 */}
                  <div className="mt-2">
                    {item.itemStatus === 'CANCELLED' ? (
                      <span className="inline-block px-2 py-1 bg-red-100 text-red-800 text-xs font-semibold rounded">
                        취소됨
                      </span>
                    ) : (
                      <span className="inline-block px-2 py-1 bg-green-100 text-green-800 text-xs font-semibold rounded">
                        배송중
                      </span>
                    )}
                  </div>
                </div>
              </div>
            ))}
          </div>

          {/* 주문 푸터 */}
          <div className="bg-gray-50 px-6 py-4 border-t border-gray-200 flex justify-between items-center">
            <div className="text-right">
              <p className="text-sm text-gray-600">최종 결제액</p>
              <p className="text-xl font-bold text-gray-900">
                {order.paymentAmount.toLocaleString()}원
              </p>
            </div>

            <div className="flex gap-3">
              {/* 상세 보기 */}
              <Link
                href={`/order-complete/${order.orderId}`}
                className="px-4 py-2 border border-gray-300 text-gray-700 font-medium rounded-lg hover:bg-gray-100 transition-colors"
              >
                상세보기
              </Link>

              {/* 부분취소 버튼 (취소 불가능한 상품이 있을 때만) */}
              {order.items.some(
                (item) => item.itemStatus === 'COMPLETED'
              ) && (
                <button
                  onClick={() => onCancelClick?.(order)}
                  className="px-4 py-2 border border-red-300 text-red-700 font-medium rounded-lg hover:bg-red-50 transition-colors"
                >
                  부분취소
                </button>
              )}
            </div>
          </div>
        </div>
      ))}

      {/* 페이징 */}
      {totalPages > 1 && (
        <div className="flex justify-center items-center gap-2 mt-8">
          <button
            onClick={() => setPage(Math.max(0, page - 1))}
            disabled={page === 0}
            className="px-3 py-2 border border-gray-300 rounded-lg text-gray-700 hover:bg-gray-50 disabled:opacity-50 disabled:cursor-not-allowed transition-colors"
          >
            이전
          </button>

          {Array.from({ length: totalPages }).map((_, i) => (
            <button
              key={i}
              onClick={() => setPage(i)}
              className={`px-3 py-2 rounded-lg font-medium transition-colors ${
                page === i
                  ? 'bg-blue-600 text-white'
                  : 'border border-gray-300 text-gray-700 hover:bg-gray-50'
              }`}
            >
              {i + 1}
            </button>
          ))}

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
)

OrderList.displayName = 'OrderList'

export default OrderList
