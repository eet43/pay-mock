'use client'

import { useState } from 'react'
import { CartItem as CartItemType } from '@/app/lib/api/cart'
import { useCartStore } from '@/app/lib/store/cartStore'

interface CartItemProps {
  item: CartItemType
  isSelected?: boolean
  onSelect?: (cartItemId: number, selected: boolean) => void
}

export default function CartItem({ item, isSelected = false, onSelect }: CartItemProps) {
  const [isUpdating, setIsUpdating] = useState(false)
  const updateQuantity = useCartStore((state) => state.updateQuantity)
  const removeItem = useCartStore((state) => state.removeItem)

  const handleQuantityChange = async (newQuantity: number) => {
    if (newQuantity < 1 || newQuantity > item.stock) {
      return
    }

    try {
      setIsUpdating(true)
      await updateQuantity(item.cartItemId, newQuantity)
    } catch (error) {
      console.error('Failed to update quantity:', error)
    } finally {
      setIsUpdating(false)
    }
  }

  const handleRemove = async () => {
    if (window.confirm('이 상품을 장바구니에서 삭제하시겠습니까?')) {
      try {
        setIsUpdating(true)
        await removeItem(item.cartItemId)
      } catch (error) {
        console.error('Failed to remove item:', error)
      } finally {
        setIsUpdating(false)
      }
    }
  }

  const formattedUnitPrice = item.unitPrice.toLocaleString('ko-KR')
  const formattedTotalPrice = item.totalPrice.toLocaleString('ko-KR')

  return (
    <div className="border-b border-gray-200 p-4 sm:p-6 hover:bg-gray-50 transition-colors">
      {/* 상품 헤더 (체크박스 + 상품명) */}
      <div className="flex items-start gap-3 mb-4">
        <input
          type="checkbox"
          id={`select-${item.cartItemId}`}
          checked={isSelected}
          onChange={(e) => onSelect?.(item.cartItemId, e.target.checked)}
          className="w-5 h-5 rounded border-gray-300 text-blue-600 cursor-pointer mt-1"
        />
        <label
          htmlFor={`select-${item.cartItemId}`}
          className="flex-1 cursor-pointer"
        >
          <h3 className="text-base sm:text-lg font-semibold text-gray-900">
            {item.productName}
          </h3>
        </label>
        <button
          onClick={handleRemove}
          disabled={isUpdating}
          className="text-gray-400 hover:text-gray-600 disabled:opacity-50"
          title="삭제"
        >
          <svg className="w-5 h-5" fill="currentColor" viewBox="0 0 20 20">
            <path
              fillRule="evenodd"
              d="M4.293 4.293a1 1 0 011.414 0L10 8.586l4.293-4.293a1 1 0 111.414 1.414L11.414 10l4.293 4.293a1 1 0 01-1.414 1.414L10 11.414l-4.293 4.293a1 1 0 01-1.414-1.414L8.586 10 4.293 5.707a1 1 0 010-1.414z"
              clipRule="evenodd"
            />
          </svg>
        </button>
      </div>

      {/* 상품 이미지와 정보 */}
      <div className="flex gap-4">
        {/* 상품 이미지 */}
        <div className="flex-shrink-0">
          <img
            src={item.imageUrl}
            alt={item.productName}
            className="w-20 h-20 sm:w-24 sm:h-24 object-cover rounded-lg bg-gray-100"
            onError={(e) => {
              const target = e.target as HTMLImageElement
              target.src =
                'data:image/svg+xml,%3Csvg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100"%3E%3Crect fill="%23f0f0f0" width="100" height="100"/%3E%3Ctext x="50%25" y="50%25" text-anchor="middle" dy=".3em" fill="%23999" font-size="12"%3ENo Image%3C/text%3E%3C/svg%3E'
            }}
          />
        </div>

        {/* 상품 정보 */}
        <div className="flex-1 min-w-0">
          {/* 선택 옵션 (있으면) */}
          <div className="text-xs sm:text-sm text-gray-600 mb-3 space-y-1">
            <p>색: 01.화이트 / 사이즈: 세트길이: 나비주름형 161-250</p>
            <div className="flex gap-2 text-blue-600">
              <button className="hover:underline">옵션 변경</button>
              <span>|</span>
              <button className="hover:underline">바로구매</button>
            </div>
          </div>

          {/* 수량 조절 */}
          <div className="flex items-center gap-2">
            <div className="flex items-center border border-gray-300 rounded">
              <button
                onClick={() => handleQuantityChange(item.quantity - 1)}
                disabled={item.quantity <= 1 || isUpdating}
                className="px-2 py-1 text-gray-600 hover:bg-gray-100 disabled:opacity-50 disabled:cursor-not-allowed text-sm"
              >
                −
              </button>
              <input
                type="number"
                min="1"
                max={item.stock}
                value={item.quantity}
                onChange={(e) =>
                  handleQuantityChange(parseInt(e.target.value) || 1)
                }
                disabled={isUpdating}
                className="w-10 py-1 text-center border-0 outline-none disabled:opacity-50 text-sm"
              />
              <button
                onClick={() => handleQuantityChange(item.quantity + 1)}
                disabled={item.quantity >= item.stock || isUpdating}
                className="px-2 py-1 text-gray-600 hover:bg-gray-100 disabled:opacity-50 disabled:cursor-not-allowed text-sm"
              >
                +
              </button>
            </div>

            {/* 가격 */}
            <div className="flex-1 text-right">
              <p className="text-sm sm:text-base font-bold text-gray-900">
                {formattedTotalPrice}원
              </p>
            </div>
          </div>
        </div>
      </div>
    </div>
  )
}
