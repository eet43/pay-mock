'use client'

import { useCheckoutStore } from '@/app/lib/store/checkoutStore'

/**
 * 결제 수단 선택 컴포넌트
 * - 신용카드 (CARD)
 *
 * 참고: 포인트 사용은 OrderSummary에서 처리
 * - 포인트 금액 == 결제 금액이면 포인트만으로 결제
 * - 그 외에는 포인트 차감 후 카드 결제
 */
export default function PaymentMethodSelect() {
  const setPaymentMethod = useCheckoutStore((state) => state.setPaymentMethod)

  // 신용카드만 표시 (후에 무통장입금 등 추가 가능)
  const paymentMethods = [
    {
      id: 'CARD' as const,
      label: '신용카드',
      icon: '💳',
      description: '모든 신용카드 사용 가능',
    },
  ]

  // 페이지 진입 시 기본값을 신용카드로 설정
  const paymentMethod = useCheckoutStore((state) => state.paymentMethod)
  if (!paymentMethod) {
    setPaymentMethod('CARD')
  }

  return (
    <div className="bg-white rounded-lg border border-gray-200 p-6">
      <h3 className="text-lg font-bold text-gray-900 mb-6">결제 수단</h3>

      {/* 결제 수단 선택 라디오 버튼들 */}
      <div className="space-y-3">
        {paymentMethods.map((method) => (
          <label
            key={method.id}
            className="flex items-center p-4 border border-gray-200 rounded-lg transition-colors cursor-pointer hover:bg-blue-50 hover:border-blue-300 bg-blue-50 border-blue-300"
          >
            <input
              type="radio"
              name="payment-method"
              value={method.id}
              checked={true}
              onChange={() => setPaymentMethod(method.id)}
              className="w-4 h-4 text-blue-600 border-gray-300"
            />
            <span className="ml-3 text-2xl">{method.icon}</span>
            <div className="ml-3">
              <p className="font-semibold text-gray-900">{method.label}</p>
              <p className="text-sm text-gray-600">
                {method.description}
              </p>
            </div>
          </label>
        ))}
      </div>
    </div>
  )
}
