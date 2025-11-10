'use client'

import { useCheckoutStore } from '@/app/lib/store/checkoutStore'

/**
 * 주문서 - 배송지 정보 입력 컴포넌트
 */
export default function CheckoutShippingInfo() {
  const shippingName = useCheckoutStore((state) => state.shippingName)
  const shippingPhone = useCheckoutStore((state) => state.shippingPhone)
  const shippingAddress = useCheckoutStore((state) => state.shippingAddress)
  const setShippingInfo = useCheckoutStore((state) => state.setShippingInfo)

  const handleChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const { name, value } = e.target
    switch (name) {
      case 'name':
        setShippingInfo(value, shippingPhone, shippingAddress)
        break
      case 'phone':
        setShippingInfo(shippingName, value, shippingAddress)
        break
      case 'address':
        setShippingInfo(shippingName, shippingPhone, value)
        break
      default:
        break
    }
  }

  return (
    <div className="border-b border-gray-200 py-6">
      <div className="flex items-center justify-between mb-4">
        <h3 className="text-lg font-bold text-gray-900">배송지</h3>
        <button className="text-xs text-blue-600 hover:text-blue-700 font-medium">
          주문자정보로 설정
        </button>
      </div>

      <div className="space-y-3">
        {/* 수령자 */}
        <div className="flex items-center gap-4">
          <label className="w-24 text-sm font-medium text-gray-700">수령자</label>
          <input
            type="text"
            name="name"
            value={shippingName}
            onChange={handleChange}
            className="flex-1 px-3 py-2 border border-gray-300 rounded-lg text-sm focus:outline-none focus:border-blue-500"
            placeholder="수령자 이름"
          />
        </div>

        {/* 휴대폰 */}
        <div className="flex items-center gap-4">
          <label className="w-24 text-sm font-medium text-gray-700">휴대폰</label>
          <div className="flex-1 flex gap-2">
            <input
              type="text"
              name="phone"
              value={shippingPhone}
              onChange={handleChange}
              className="flex-1 px-3 py-2 border border-gray-300 rounded-lg text-sm focus:outline-none focus:border-blue-500"
              placeholder="010-0000-0000"
            />
            <select className="px-3 py-2 border border-gray-300 rounded-lg text-sm bg-white focus:outline-none focus:border-blue-500">
              <option>선택하세요</option>
              <option>010</option>
              <option>011</option>
              <option>016</option>
              <option>017</option>
              <option>018</option>
              <option>019</option>
            </select>
          </div>
        </div>

        {/* 주소 */}
        <div className="flex items-start gap-4">
          <label className="w-24 text-sm font-medium text-gray-700 pt-2">주소</label>
          <input
            type="text"
            name="address"
            value={shippingAddress}
            onChange={handleChange}
            className="flex-1 px-3 py-2 border border-gray-300 rounded-lg text-sm focus:outline-none focus:border-blue-500"
            placeholder="배송지 주소"
          />
        </div>

        {/* 배송지저장 */}
        <div className="flex items-center gap-4">
          <div className="w-24"></div>
          <label className="flex items-center gap-2 text-sm text-gray-700 cursor-pointer">
            <input
              type="checkbox"
              className="w-4 h-4 border-gray-300 rounded"
            />
            <span>배송지저장</span>
          </label>
        </div>

        {/* 배송 요청 */}
        <div className="flex items-start gap-4">
          <label className="w-24 text-sm font-medium text-gray-700 pt-2">배송요청</label>
          <textarea
            className="flex-1 px-3 py-2 border border-gray-300 rounded-lg text-sm focus:outline-none focus:border-blue-500"
            rows={2}
            placeholder="배송 요청사항을 입력해주세요"
          ></textarea>
        </div>
      </div>
    </div>
  )
}
