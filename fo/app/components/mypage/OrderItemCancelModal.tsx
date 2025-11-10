'use client'

import { useState } from 'react'
import { OrderResponse, cancelOrderItems, cancelOrderAll } from '@/app/lib/api/order'

interface OrderItemCancelModalProps {
  order: OrderResponse
  isOpen: boolean
  onClose: () => void
  onSuccess: () => void
}

/**
 * 주문 부분취소 모달 컴포넌트
 */
export default function OrderItemCancelModal({
  order,
  isOpen,
  onClose,
  onSuccess,
}: OrderItemCancelModalProps) {
  const [selectedItems, setSelectedItems] = useState<Set<number>>(new Set())
  const [cancelReason, setCancelReason] = useState('')
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [error, setError] = useState<string | null>(null)

  // 취소 가능한 상품 (COMPLETED 상태만)
  const cancellableItems = order.items.filter(
    (item) => item.itemStatus === 'COMPLETED'
  )

  const handleSelectItem = (productId: number, selected: boolean) => {
    const newSelected = new Set(selectedItems)
    if (selected) {
      newSelected.add(productId)
    } else {
      newSelected.delete(productId)
    }
    setSelectedItems(newSelected)
  }

  const handleSelectAll = (selected: boolean) => {
    if (selected) {
      const allIds = new Set(cancellableItems.map((item) => item.productId))
      setSelectedItems(allIds)
    } else {
      setSelectedItems(new Set())
    }
  }

  // 모든 취소 가능한 상품이 선택되었는지 확인
  const isAllItemsSelected =
    selectedItems.size > 0 &&
    selectedItems.size === cancellableItems.length

  const handleSubmit = async (e: React.FormEvent<HTMLFormElement>) => {
    e.preventDefault()

    if (selectedItems.size === 0) {
      setError('취소할 상품을 선택해주세요.')
      return
    }

    try {
      setIsSubmitting(true)
      setError(null)

      // ✅ 이미 부분취소가 발생했으면 반드시 부분취소 API만 호출
      // (카드/포인트 환불액이 다를 수 있으므로)
      const hasCancelledItems = order.items.some((item) => item.itemStatus === 'CANCELLED')

      console.log('🔴 Cancel decision - hasCancelledItems:', hasCancelledItems)

      if (hasCancelledItems) {
        // 일부 상품이 이미 취소됨 → 반드시 부분취소 API
        console.log('🔴 Some items already cancelled → using partial cancel API')
        const orderItemIds = order.items
          .filter((item) => selectedItems.has(item.productId) && item.itemStatus === 'COMPLETED')
          .map((item) => item.orderItemId)
          .filter((id): id is number => id !== null)

        await cancelOrderItems(order.orderId, {
          orderItemIds,
          cancelReason: cancelReason || undefined,
        })
        console.log('🔴 Called partial cancel API')
      } else {
        // 아직 취소된 상품 없음 → 모든 상품 선택 시 전체취소 API, 일부만 선택 시 부분취소 API
        const completedItems = order.items.filter((item) => item.itemStatus === 'COMPLETED')
        const selectedCompletedItems = Array.from(selectedItems).filter(
          (productId) => order.items.some(
            (item) => item.productId === productId && item.itemStatus === 'COMPLETED'
          )
        )

        console.log('🔴 No prior cancellation - completedItems:', completedItems.length, 'selectedCompleted:', selectedCompletedItems.length)

        // 모든 취소 가능한 상품이 선택됨 → 전체취소 API
        if (selectedCompletedItems.length === completedItems.length && completedItems.length > 0) {
          await cancelOrderAll(order.orderId)
          console.log('🔴 Called total cancel API')
        } else {
          // 일부만 선택됨 → 부분취소 API
          const orderItemIds = order.items
            .filter((item) => selectedItems.has(item.productId) && item.itemStatus === 'COMPLETED')
            .map((item) => item.orderItemId)
            .filter((id): id is number => id !== null)

          await cancelOrderItems(order.orderId, {
            orderItemIds,
            cancelReason: cancelReason || undefined,
          })
          console.log('🔴 Called partial cancel API')
        }
      }

      // 성공 처리
      setSelectedItems(new Set())
      setCancelReason('')
      onSuccess()
      onClose()
    } catch (err) {
      const errorMessage =
        err instanceof Error
          ? err.message
          : '주문 취소 요청에 실패했습니다.'
      setError(errorMessage)
      console.error('Failed to cancel order:', err)
    } finally {
      setIsSubmitting(false)
    }
  }

  // 계산: 취소할 상품의 총액
  const cancelAmount = order.items
    .filter((item) => selectedItems.has(item.productId))
    .reduce((sum, item) => sum + item.totalPrice, 0)

  // ✅ 환불 규칙: 카드 먼저 환불, 남은 금액을 포인트에서 환불
  // 예: 원주문 = 110,000 (카드 100 + 포인트 109,900), 취소액 = 80,000
  // → 카드 환불: min(100, 80,000) = 100
  // → 포인트 환불: min(109,900, 80,000 - 100) = 79,900
  let refundCardAmount = Math.min(order.paymentAmount, cancelAmount)
  let refundPoint = Math.min(order.pointAmount, cancelAmount - refundCardAmount)

  if (!isOpen) {
    return null
  }

  return (
    <div className="fixed inset-0 z-50 overflow-y-auto">
      {/* 배경 오버레이 */}
      <div
        className="fixed inset-0 bg-black bg-opacity-50 transition-opacity"
        onClick={onClose}
      ></div>

      {/* 모달 */}
      <div className="flex items-center justify-center min-h-screen px-4 py-8 sm:p-0">
        <div className="relative bg-white rounded-lg shadow-xl max-w-2xl w-full">
          {/* 헤더 */}
          <div className="px-6 py-4 border-b border-gray-200 flex justify-between items-center">
            <h2 className="text-xl font-bold text-gray-900">
              {isAllItemsSelected ? '주문 전체취소' : '주문 부분취소'}
            </h2>
            <button
              onClick={onClose}
              className="text-gray-400 hover:text-gray-600 text-2xl leading-none"
            >
              ×
            </button>
          </div>

          {/* 콘텐츠 */}
          <form onSubmit={handleSubmit} className="p-6 space-y-6">
            {/* 에러 메시지 */}
            {error && (
              <div className="p-4 bg-red-50 border border-red-200 rounded-lg text-red-700 text-sm">
                {error}
              </div>
            )}

            {/* 주문번호 */}
            <div>
              <p className="text-sm text-gray-600">주문번호</p>
              <p className="text-lg font-semibold text-gray-900">
                {order.orderNumber}
              </p>
            </div>

            {/* 취소할 상품 선택 */}
            <div>
              <div className="flex items-center justify-between mb-4">
                <h3 className="font-semibold text-gray-900">
                  취소할 상품 선택
                </h3>
                <label className="flex items-center gap-2 text-sm">
                  <input
                    type="checkbox"
                    checked={selectedItems.size === cancellableItems.length && cancellableItems.length > 0}
                    onChange={(e) => handleSelectAll(e.target.checked)}
                    className="rounded border-gray-300"
                  />
                  <span className="text-gray-600">모두 선택</span>
                </label>
              </div>

              <div className="space-y-2 border border-gray-200 rounded-lg divide-y max-h-48 overflow-y-auto">
                {order.items.map((item) => {
                  // ✅ CANCELLED 상품은 표시하지 않음
                  if (item.itemStatus === 'CANCELLED') {
                    return null
                  }

                  return (
                    <div key={item.productId} className="p-3 flex items-center gap-3">
                      <input
                        type="checkbox"
                        id={`item-${item.productId}`}
                        checked={selectedItems.has(item.productId)}
                        onChange={(e) =>
                          handleSelectItem(item.productId, e.target.checked)
                        }
                        className="rounded border-gray-300"
                      />
                      <label
                        htmlFor={`item-${item.productId}`}
                        className="flex-1 cursor-pointer"
                      >
                        <p className="font-medium text-gray-900">
                          {item.productName}
                        </p>
                        <p className="text-sm text-gray-600">
                          {item.price.toLocaleString()}원 × {item.quantity}개 ={' '}
                          <span className="font-semibold">
                            {item.totalPrice.toLocaleString()}원
                          </span>
                        </p>
                      </label>
                    </div>
                  )
                })}
              </div>
            </div>

            {/* 취소 사유 */}
            <div>
              <label
                htmlFor="cancel-reason"
                className="block text-sm font-medium text-gray-700 mb-2"
              >
                취소 사유 (선택사항)
              </label>
              <textarea
                id="cancel-reason"
                value={cancelReason}
                onChange={(e) => setCancelReason(e.target.value)}
                rows={3}
                className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:outline-none focus:border-blue-500 focus:ring-1 focus:ring-blue-500"
                placeholder="취소 사유를 입력해주세요 (선택사항)"
              />
            </div>

            {/* 환불 정보 */}
            {selectedItems.size > 0 && (
              <div className="p-4 bg-blue-50 border border-blue-200 rounded-lg space-y-2">
                <h4 className="font-semibold text-gray-900">환불 예정액</h4>
                <div className="space-y-1 text-sm">
                  <div className="flex justify-between">
                    <span className="text-gray-600">취소할 상품액</span>
                    <span className="font-medium">
                      {cancelAmount.toLocaleString()}원
                    </span>
                  </div>
                  <div className="border-t border-blue-200 pt-2 flex justify-between">
                    <span className="text-gray-600">카드 환불</span>
                    <span className="font-medium text-blue-600">
                      +{refundCardAmount.toLocaleString()}원
                    </span>
                  </div>
                  <div className="flex justify-between">
                    <span className="text-gray-600">적립금 환불</span>
                    <span className="font-medium text-blue-600">
                      +{refundPoint.toLocaleString()}원
                    </span>
                  </div>
                </div>
              </div>
            )}

            {/* 버튼 */}
            <div className="flex gap-3 justify-end pt-4 border-t border-gray-200">
              <button
                type="button"
                onClick={onClose}
                className="px-6 py-2 border border-gray-300 text-gray-700 font-medium rounded-lg hover:bg-gray-50 transition-colors"
              >
                취소
              </button>
              <button
                type="submit"
                disabled={selectedItems.size === 0 || isSubmitting}
                className="px-6 py-2 bg-red-600 text-white font-medium rounded-lg hover:bg-red-700 disabled:bg-gray-400 disabled:cursor-not-allowed transition-colors"
              >
                {isSubmitting
                  ? '처리 중...'
                  : isAllItemsSelected
                    ? '전체취소 확인'
                    : '부분취소 확인'}
              </button>
            </div>
          </form>
        </div>
      </div>
    </div>
  )
}
