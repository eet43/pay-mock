'use client'

import { useCheckoutStore } from '@/app/lib/store/checkoutStore'

/**
 * 적립금 입력 컴포넌트
 */
export default function PointsInput() {
  const availablePoints = useCheckoutStore((state) => state.availablePoints)
  const pointAmount = useCheckoutStore((state) => state.pointAmount)
  const totalAmount = useCheckoutStore((state) => state.totalAmount)
  const setPointAmount = useCheckoutStore((state) => state.setPointAmount)

  const handleInputChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const value = parseInt(e.target.value, 10)

    // 유효성 검사
    if (isNaN(value)) {
      setPointAmount(0)
      return
    }

    // 범위 검사: 0 이상 사용가능액 이하, 총액 이하
    const maxUse = Math.min(availablePoints, totalAmount)
    const validAmount = Math.max(0, Math.min(value, maxUse))

    setPointAmount(validAmount)
  }

  const handleQuickSelect = (percentage: number) => {
    const maxUse = Math.min(availablePoints, totalAmount)
    const amount = Math.floor((totalAmount * percentage) / 100)
    const validAmount = Math.min(amount, maxUse)
    setPointAmount(validAmount)
  }

  const maxUsablePoints = Math.min(availablePoints, totalAmount)
  const isExceeding = pointAmount > maxUsablePoints

  return (
    <div className="bg-white rounded-lg border border-gray-200 p-6">
      <h3 className="text-lg font-bold text-gray-900 mb-6">적립금 사용</h3>

      {/* 사용 가능 적립금 표시 */}
      <div className="mb-4 p-4 bg-blue-50 rounded-lg border border-blue-200">
        <div className="flex justify-between items-center">
          <span className="text-gray-700">사용 가능한 적립금</span>
          <span className="text-xl font-bold text-blue-600">
            {availablePoints.toLocaleString()}원
          </span>
        </div>
      </div>

      {/* 적립금 입력 필드 */}
      <div className="mb-6">
        <label
          htmlFor="points-input"
          className="block text-sm font-medium text-gray-700 mb-2"
        >
          사용할 적립금
        </label>
        <div className="relative">
          <input
            type="number"
            id="points-input"
            value={pointAmount}
            onChange={handleInputChange}
            min="0"
            max={maxUsablePoints}
            className={`w-full px-4 py-3 border rounded-lg focus:outline-none focus:ring-1 ${
              isExceeding
                ? 'border-red-500 focus:border-red-500 focus:ring-red-500'
                : 'border-gray-300 focus:border-blue-500 focus:ring-blue-500'
            }`}
            placeholder="0"
          />
          <span className="absolute right-4 top-3 text-gray-500">원</span>
        </div>
        {isExceeding && (
          <p className="mt-2 text-sm text-red-600">
            사용 가능한 적립금을 초과했습니다.
          </p>
        )}
      </div>

      {/* 빠른 선택 버튼 */}
      <div className="mb-6">
        <p className="text-sm font-medium text-gray-700 mb-3">
          빠른 선택:
        </p>
        <div className="grid grid-cols-4 gap-2">
          <button
            onClick={() => setPointAmount(0)}
            className="px-3 py-2 text-sm font-medium rounded-lg border border-gray-300 text-gray-700 hover:bg-gray-50 transition-colors"
          >
            사용안함
          </button>
          <button
            onClick={() => handleQuickSelect(25)}
            className="px-3 py-2 text-sm font-medium rounded-lg border border-gray-300 text-gray-700 hover:bg-gray-50 transition-colors"
          >
            25%
          </button>
          <button
            onClick={() => handleQuickSelect(50)}
            className="px-3 py-2 text-sm font-medium rounded-lg border border-gray-300 text-gray-700 hover:bg-gray-50 transition-colors"
          >
            50%
          </button>
          <button
            onClick={() => handleQuickSelect(100)}
            className="px-3 py-2 text-sm font-medium rounded-lg border border-blue-300 bg-blue-50 text-blue-700 hover:bg-blue-100 transition-colors"
          >
            전부 사용
          </button>
        </div>
      </div>

      {/* 사용 적립금 표시 */}
      <div className="p-4 bg-gray-50 rounded-lg border border-gray-200">
        <div className="flex justify-between items-center">
          <span className="text-gray-700">사용할 적립금</span>
          <span className="text-lg font-bold text-red-600">
            -{pointAmount.toLocaleString()}원
          </span>
        </div>
      </div>
    </div>
  )
}
