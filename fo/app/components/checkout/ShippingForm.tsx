'use client'

import { useCheckoutStore } from '@/app/lib/store/checkoutStore'

/**
 * 배송지 입력 폼 컴포넌트
 */
export default function ShippingForm() {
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
    <div className="bg-white rounded-lg border border-gray-200 p-6">
      <h3 className="text-lg font-bold text-gray-900 mb-6">배송지 정보</h3>

      {/* 수령인 이름 */}
      <div className="mb-4">
        <label
          htmlFor="shipping-name"
          className="block text-sm font-medium text-gray-700 mb-2"
        >
          수령인 이름
        </label>
        <input
          type="text"
          id="shipping-name"
          name="name"
          value={shippingName}
          onChange={handleChange}
          className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:outline-none focus:border-blue-500 focus:ring-1 focus:ring-blue-500"
          placeholder="수령인 이름을 입력하세요"
          required
        />
      </div>

      {/* 전화번호 */}
      <div className="mb-4">
        <label
          htmlFor="shipping-phone"
          className="block text-sm font-medium text-gray-700 mb-2"
        >
          전화번호
        </label>
        <input
          type="tel"
          id="shipping-phone"
          name="phone"
          value={shippingPhone}
          onChange={handleChange}
          className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:outline-none focus:border-blue-500 focus:ring-1 focus:ring-blue-500"
          placeholder="010-0000-0000"
          required
        />
      </div>

      {/* 배송지 주소 */}
      <div className="mb-6">
        <label
          htmlFor="shipping-address"
          className="block text-sm font-medium text-gray-700 mb-2"
        >
          배송지 주소
        </label>
        <input
          type="text"
          id="shipping-address"
          name="address"
          value={shippingAddress}
          onChange={handleChange}
          className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:outline-none focus:border-blue-500 focus:ring-1 focus:ring-blue-500"
          placeholder="배송지 주소를 입력하세요"
          required
        />
      </div>
    </div>
  )
}
