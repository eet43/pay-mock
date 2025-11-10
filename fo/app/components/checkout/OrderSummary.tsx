'use client'

import { useState } from 'react'
import { useCheckoutStore } from '@/app/lib/store/checkoutStore'

/**
 * 주문 금액 요약 컴포넌트 (우측 사이드바)
 */
export default function OrderSummary() {
  const totalAmount = useCheckoutStore((state) => state.totalAmount)
  const pointAmount = useCheckoutStore((state) => state.pointAmount)
  const paymentAmount = useCheckoutStore((state) => state.paymentAmount)
  const availablePoints = useCheckoutStore((state) => state.availablePoints)
  const setPointAmount = useCheckoutStore((state) => state.setPointAmount)

  const [showPointsInput, setShowPointsInput] = useState(false)

  const handlePointsChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const value = parseInt(e.target.value, 10)
    if (isNaN(value)) {
      setPointAmount(0)
    } else {
      const maxUse = Math.min(availablePoints, totalAmount)
      setPointAmount(Math.max(0, Math.min(value, maxUse)))
    }
  }

  return (
    <div className="bg-white rounded-lg border border-gray-300 p-6">
      {/* 헤더 */}
      <h3 className="text-base font-bold text-gray-900 mb-6">결제금액</h3>

      {/* 상품 금액 */}
      <div className="space-y-3 mb-6 pb-6 border-b border-gray-200">
        <div className="flex justify-between items-center text-sm">
          <span className="text-gray-600">상품금액</span>
          <span className="text-gray-900 font-medium">
            {totalAmount.toLocaleString()}원
          </span>
        </div>

        <div className="flex justify-between items-center text-sm">
          <span className="text-gray-600">배송비</span>
          <span className="text-gray-900 font-medium">
            0원
          </span>
        </div>
      </div>

      {/* 할인/포인트 섹션 */}
      <div className="mb-6 pb-6 border-b border-gray-200">
        <div className="flex justify-between items-center mb-3">
          <span className="text-sm font-medium text-gray-700">포인트 사용</span>
          <button
            onClick={() => setShowPointsInput(!showPointsInput)}
            className="text-xs text-blue-600 hover:text-blue-700 font-medium"
          >
            {showPointsInput ? '닫기' : '입력하기'}
          </button>
        </div>

        {showPointsInput && (
          <div className="mb-3 flex gap-2">
            <input
              type="number"
              value={pointAmount}
              onChange={handlePointsChange}
              min="0"
              max={Math.min(availablePoints, totalAmount)}
              className="flex-1 px-2 py-2 border border-gray-300 rounded text-sm focus:outline-none focus:border-blue-500"
              placeholder="0"
            />
            <span className="text-sm text-gray-600">원</span>
          </div>
        )}

        {pointAmount > 0 && (
          <div className="flex justify-between items-center text-sm">
            <span className="text-gray-600">포인트</span>
            <span className="text-red-600 font-medium">
              -{pointAmount.toLocaleString()}원
            </span>
          </div>
        )}

        {availablePoints > 0 && (
          <p className="text-xs text-gray-500 mt-2">
            사용 가능: {Math.min(availablePoints, totalAmount).toLocaleString()}원
          </p>
        )}
      </div>

      {/* 최종 결제액 (강조) */}
      <div className="mb-4">
        <div className="flex justify-between items-baseline">
          <span className="text-sm font-medium text-gray-700">최종 결제액</span>
          <span className="text-3xl font-bold text-blue-600">
            {paymentAmount.toLocaleString()}
          </span>
        </div>
        <p className="text-right text-xs text-gray-400 mt-1">원</p>
      </div>

      {/* 경고: 최소 결제액 */}
      {totalAmount < 100 && (
        <div className="p-3 bg-red-50 border border-red-200 rounded text-xs text-red-600 text-center">
          최소 결제액(100원)을 넘지 못합니다.
        </div>
      )}

      {/* 주의사항 */}
      <div className="mt-4 pt-4 border-t border-gray-200">
        <p className="text-xs text-gray-500 leading-relaxed">
          정기배송 · 대금 설명문제는 구매하기 직후에 처리되므로 구매완료 이후 취소신청 불가능합니다.
        </p>
      </div>
    </div>
  )
}
