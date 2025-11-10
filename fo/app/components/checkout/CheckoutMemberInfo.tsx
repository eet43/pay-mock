'use client'

import { useCheckoutStore } from '@/app/lib/store/checkoutStore'

/**
 * 주문서 - 주문자 정보 컴포넌트
 */
export default function CheckoutMemberInfo() {
  const memberInfo = useCheckoutStore((state) => state.memberInfo)

  if (!memberInfo) {
    return null
  }

  return (
    <div className="border-b border-gray-200 pb-6">
      <h3 className="text-lg font-bold text-gray-900 mb-4">주문자</h3>

      <div className="space-y-3">
        {/* 이름 */}
        <div className="flex items-center gap-4">
          <label className="w-24 text-sm font-medium text-gray-700">이름</label>
          <input
            type="text"
            defaultValue={memberInfo.name}
            className="flex-1 px-3 py-2 border border-gray-300 rounded-lg text-sm bg-gray-50"
            disabled
          />
        </div>

        {/* 휴대폰 */}
        <div className="flex items-center gap-4">
          <label className="w-24 text-sm font-medium text-gray-700">휴대폰</label>
          <input
            type="tel"
            defaultValue={memberInfo.phone}
            className="flex-1 px-3 py-2 border border-gray-300 rounded-lg text-sm bg-gray-50"
            disabled
          />
        </div>

        {/* 주소 */}
        <div className="flex items-start gap-4">
          <label className="w-24 text-sm font-medium text-gray-700 pt-2">주소</label>
          <input
            type="text"
            defaultValue={memberInfo.address}
            className="flex-1 px-3 py-2 border border-gray-300 rounded-lg text-sm bg-gray-50"
            disabled
          />
        </div>
      </div>
    </div>
  )
}
