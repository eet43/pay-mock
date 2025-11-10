'use client'

import { useEffect, useState } from 'react'
import { useRouter } from 'next/navigation'
import Link from 'next/link'
import CartItem from '@/app/components/cart/CartItem'
import CartSummary from '@/app/components/cart/CartSummary'
import { useCartStore } from '@/app/lib/store/cartStore'

export default function CartPage() {
  const router = useRouter()
  const cartItems = useCartStore((state) => state.cartItems)
  const totalPrice = useCartStore((state) => state.totalPrice)
  const itemCount = useCartStore((state) => state.itemCount)
  const isLoading = useCartStore((state) => state.isLoading)
  const error = useCartStore((state) => state.error)
  const fetchCart = useCartStore((state) => state.fetchCart)
  const clearCart = useCartStore((state) => state.clearCart)

  const [selectedItems, setSelectedItems] = useState<Set<number>>(new Set())

  // 페이지 진입 시 장바구니 조회
  useEffect(() => {
    fetchCart()
  }, [fetchCart])

  const handleSelectItem = (cartItemId: number, selected: boolean) => {
    const newSelected = new Set(selectedItems)
    if (selected) {
      newSelected.add(cartItemId)
    } else {
      newSelected.delete(cartItemId)
    }
    setSelectedItems(newSelected)
  }

  const handleSelectAll = (selected: boolean) => {
    if (selected) {
      const allIds = new Set(cartItems.map((item) => item.cartItemId))
      setSelectedItems(allIds)
    } else {
      setSelectedItems(new Set())
    }
  }

  const handleClearCart = async () => {
    if (window.confirm('장바구니의 모든 상품을 삭제하시겠습니까?')) {
      try {
        await clearCart()
      } catch (error) {
        console.error('Failed to clear cart:', error)
      }
    }
  }

  const handleCheckout = () => {
    if (selectedItems.size === 0) {
      alert('선택한 상품이 없습니다.')
      return
    }
    // 선택한 장바구니 아이템 IDs를 쿼리 파라미터로 전달
    const cartItemIds = Array.from(selectedItems).join(',')
    router.push(`/checkout?cartItemIds=${cartItemIds}`)
  }

  // 로딩 상태
  if (isLoading) {
    return (
      <main className="min-h-screen bg-gray-50 py-8">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="flex justify-center items-center py-24">
            <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-blue-500"></div>
            <span className="ml-3 text-gray-600">장바구니를 불러오는 중...</span>
          </div>
        </div>
      </main>
    )
  }

  // 에러 상태
  if (error) {
    return (
      <main className="min-h-screen bg-gray-50 py-8">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="bg-red-50 border border-red-200 rounded-lg p-8 text-center">
            <h2 className="text-2xl font-bold text-red-800 mb-2">
              오류가 발생했습니다
            </h2>
            <p className="text-red-600 mb-6">{error}</p>
            <Link
              href="/"
              className="inline-block bg-blue-500 text-white px-6 py-2 rounded-lg hover:bg-blue-600 transition-colors"
            >
              상품 목록으로 돌아가기
            </Link>
          </div>
        </div>
      </main>
    )
  }

  // 빈 장바구니
  if (cartItems.length === 0) {
    return (
      <main className="min-h-screen bg-gray-50 py-12">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <h1 className="text-3xl font-bold text-gray-900 mb-12">장바구니</h1>

          <div className="bg-white rounded-lg shadow p-12 text-center mb-8">
            <div className="mb-6">
              <svg
                className="mx-auto h-16 w-16 text-gray-300"
                fill="none"
                stroke="currentColor"
                viewBox="0 0 24 24"
              >
                <path
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  strokeWidth={2}
                  d="M16 11V7a4 4 0 00-8 0v4M5 9h14l1 12H4L5 9z"
                />
              </svg>
            </div>
            <h2 className="text-2xl font-bold text-gray-900 mb-2">
              장바구니가 비어있습니다
            </h2>
            <p className="text-gray-600 mb-8">
              지금 상품을 추가하고 쇼핑을 시작하세요!
            </p>
            <Link
              href="/"
              className="inline-block bg-blue-600 text-white px-8 py-3 rounded-lg hover:bg-blue-700 transition-colors font-medium"
            >
              계속 쇼핑하기
            </Link>
          </div>
        </div>
      </main>
    )
  }

  const isAllSelected = selectedItems.size === cartItems.length

  // 장바구니 아이템 있음
  return (
    <main className="min-h-screen bg-gray-50 py-8">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        {/* 헤더 */}
        <h1 className="text-3xl font-bold text-gray-900 mb-8">장바구니</h1>

        {/* 메인 콘텐츠 */}
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          {/* 좌측: 장바구니 아이템 목록 */}
          <div className="lg:col-span-2">
            {/* 선택 헤더 */}
            <div className="bg-white rounded-lg border border-gray-200 p-4 sm:p-6 mb-4 flex items-center justify-between">
              <div className="flex items-center gap-3">
                <input
                  type="checkbox"
                  id="select-all"
                  checked={isAllSelected}
                  onChange={(e) => handleSelectAll(e.target.checked)}
                  className="w-5 h-5 rounded border-gray-300 text-blue-600 cursor-pointer"
                />
                <label
                  htmlFor="select-all"
                  className="text-sm font-medium text-gray-700 cursor-pointer"
                >
                  모두 선택
                </label>
              </div>
              <button
                onClick={handleClearCart}
                className="text-sm text-red-600 hover:text-red-700 hover:underline"
              >
                전체 삭제
              </button>
            </div>

            {/* 장바구니 아이템 목록 */}
            <div className="bg-white rounded-lg border border-gray-200 overflow-hidden">
              {cartItems.map((item) => (
                <CartItem
                  key={item.cartItemId}
                  item={item}
                  isSelected={selectedItems.has(item.cartItemId)}
                  onSelect={handleSelectItem}
                />
              ))}
            </div>
          </div>

          {/* 우측: 결제 요약 */}
          <CartSummary
            totalPrice={totalPrice}
            itemCount={itemCount}
            isEmpty={selectedItems.size === 0}
            onCheckout={handleCheckout}
          />
        </div>
      </div>
    </main>
  )
}
