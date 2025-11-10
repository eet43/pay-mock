'use client'

import Image from 'next/image'
import { useCheckoutStore } from '@/app/lib/store/checkoutStore'

/**
 * 주문 상품 목록 컴포넌트
 */
export default function OrderItemsList() {
  const items = useCheckoutStore((state) => state.items)

  if (items.length === 0) {
    return (
      <div className="bg-white rounded-lg border border-gray-200 p-6">
        <p className="text-center text-gray-500">주문할 상품이 없습니다.</p>
      </div>
    )
  }

  return (
    <div className="space-y-3">
      {/* 상품 목록 */}
      <div className="divide-y divide-gray-200">
        {items.map((item) => (
          <div key={item.productId} className="p-4 border border-gray-200 rounded-lg bg-white flex gap-3">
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
              <h4 className="text-sm font-semibold text-gray-900 mb-2 line-clamp-2">
                {item.productName}
              </h4>
              <p className="text-xs text-gray-600 mb-2">
                {item.price.toLocaleString()}원 x {item.quantity}개
              </p>
              <p className="text-sm font-bold text-gray-900">
                {item.totalPrice.toLocaleString()}원
              </p>
            </div>
          </div>
        ))}
      </div>
    </div>
  )
}
