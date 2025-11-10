'use client'

import Link from 'next/link'

interface CartSummaryProps {
  totalPrice: number
  itemCount: number
  isEmpty: boolean
  onCheckout?: () => void
}

export default function CartSummary({
  totalPrice,
  itemCount,
  isEmpty,
  onCheckout,
}: CartSummaryProps) {
  const formattedPrice = totalPrice.toLocaleString('ko-KR')
  const shippingPrice = 3000
  const discountPrice = 0

  return (
    <aside className="w-full lg:w-80 lg:sticky lg:top-20 lg:h-fit">
      <div className="bg-white rounded-lg border border-gray-200 p-4 sm:p-6">
        {/* 결제 정보 제목 */}
        <h3 className="text-lg font-bold text-gray-900 mb-6">총 상품금액</h3>

        {/* 가격 정보 */}
        <div className="space-y-3 mb-6">
          {/* 상품금액 */}
          <div className="flex justify-between items-center">
            <span className="text-gray-700 font-medium">총 상품금액</span>
            <span className="text-gray-900 font-bold">
              {formattedPrice}원
            </span>
          </div>

          {/* 배송비 */}
          <div className="flex justify-between items-center">
            <span className="text-gray-700 font-medium">총 배송비</span>
            <span className="text-gray-900 font-bold">
              +{shippingPrice.toLocaleString('ko-KR')}원
            </span>
          </div>

          {/* 할인가 */}
          {discountPrice > 0 && (
            <div className="flex justify-between items-center">
              <span className="text-gray-700 font-medium">총 할인금액</span>
              <span className="text-gray-900 font-bold">
                -{discountPrice.toLocaleString('ko-KR')}원
              </span>
            </div>
          )}

          {/* 결제금액 */}
          <div className="border-t border-gray-200 pt-3 mt-3">
            <div className="flex justify-between items-center">
              <span className="text-lg font-bold text-gray-900">결제금액</span>
              <span className="text-2xl font-bold text-blue-600">
                {(totalPrice + shippingPrice - discountPrice).toLocaleString('ko-KR')}원
              </span>
            </div>
          </div>
        </div>

        {/* 주문 버튼 */}
        <button
          onClick={onCheckout}
          disabled={isEmpty}
          className={`w-full py-3 font-bold rounded-lg transition-colors mb-3 ${
            isEmpty
              ? 'bg-gray-300 text-gray-600 cursor-not-allowed'
              : 'bg-blue-600 text-white hover:bg-blue-700'
          }`}
        >
          선택 상품 구매하기
        </button>

        {/* 계속 쇼핑 링크 */}
        <Link
          href="/"
          className="block w-full py-3 text-center text-gray-700 border border-gray-300 rounded-lg hover:bg-gray-50 transition-colors font-medium"
        >
          계속 쇼핑하기
        </Link>
      </div>
    </aside>
  )
}
