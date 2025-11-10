'use client'

import { useEffect, useState } from 'react'
import { useRouter, useParams } from 'next/navigation'
import Link from 'next/link'
import { Product, getProductById } from '@/app/lib/api/product'
import { useCartStore } from '@/app/lib/store/cartStore'

export default function ProductDetailPage() {
  const router = useRouter()
  const params = useParams()
  const productId = params.productId as string

  const [product, setProduct] = useState<Product | null>(null)
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [quantity, setQuantity] = useState(1)
  const [isAddingToCart, setIsAddingToCart] = useState(false)

  const addToCart = useCartStore((state) => state.addToCart)

  // 상품 상세 조회
  useEffect(() => {
    const fetchProduct = async () => {
      try {
        setIsLoading(true)
        setError(null)

        const data = await getProductById(parseInt(productId))
        setProduct(data)
      } catch (err) {
        const errorMessage =
          err instanceof Error ? err.message : '상품을 찾을 수 없습니다.'
        setError(errorMessage)
        console.error('Failed to fetch product:', err)
      } finally {
        setIsLoading(false)
      }
    }

    if (productId) {
      fetchProduct()
    }
  }, [productId])

  const handleQuantityChange = (value: number) => {
    if (product && value > 0 && value <= product.stock) {
      setQuantity(value)
    }
  }

  const handleAddToCart = async () => {
    if (!product) return

    try {
      setIsAddingToCart(true)
      await addToCart(product.productId, quantity)

      // Alert 표시
      const shouldGoToCart = window.confirm(
        `${product.productName} ${quantity}개를 장바구니에 추가했습니다.\n\n장바구니로 이동하시겠습니까?`
      )

      if (shouldGoToCart) {
        router.push('/cart')
      }
    } catch (err) {
      const errorMessage =
        err instanceof Error
          ? err.message
          : '장바구니 추가에 실패했습니다.'
      alert(`오류: ${errorMessage}`)
      console.error('Failed to add to cart:', err)
    } finally {
      setIsAddingToCart(false)
    }
  }

  // 로딩 상태
  if (isLoading) {
    return (
      <main className="min-h-screen bg-gray-50 py-12">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="flex justify-center items-center py-24">
            <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-blue-500"></div>
            <span className="ml-3 text-gray-600">상품을 불러오는 중...</span>
          </div>
        </div>
      </main>
    )
  }

  // 에러 상태
  if (error || !product) {
    return (
      <main className="min-h-screen bg-gray-50 py-12">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="bg-red-50 border border-red-200 rounded-lg p-8 text-center">
            <h2 className="text-2xl font-bold text-red-800 mb-2">
              상품을 찾을 수 없습니다
            </h2>
            <p className="text-red-600 mb-6">
              {error || '요청한 상품이 존재하지 않습니다.'}
            </p>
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

  const formattedPrice = product.price.toLocaleString('ko-KR')

  return (
    <main className="min-h-screen bg-gray-50 py-12">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        {/* 네비게이션 */}
        <div className="mb-8">
          <Link
            href="/"
            className="text-blue-500 hover:text-blue-700 font-medium"
          >
            ← 상품 목록으로 돌아가기
          </Link>
        </div>

        {/* 상품 상세 정보 */}
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-8 bg-white rounded-lg p-8 shadow">
          {/* 상품 이미지 */}
          <div className="flex items-center justify-center bg-gray-100 rounded-lg overflow-hidden h-96">
            <img
              src={product.imageUrl}
              alt={product.productName}
              className="w-full h-full object-cover"
              onError={(e) => {
                const target = e.target as HTMLImageElement
                target.src =
                  'data:image/svg+xml,%3Csvg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 400 400"%3E%3Crect fill="%23f0f0f0" width="400" height="400"/%3E%3Ctext x="50%25" y="50%25" text-anchor="middle" dy=".3em" fill="%23999" font-size="48"%3ENo Image%3C/text%3E%3C/svg%3E'
              }}
            />
          </div>

          {/* 상품 정보 */}
          <div className="flex flex-col justify-between">
            {/* 상품명 */}
            <div>
              <h1 className="text-4xl font-bold text-gray-900 mb-4">
                {product.productName}
              </h1>

              {/* 상품 설명 */}
              {product.description && (
                <p className="text-gray-600 text-lg mb-6">
                  {product.description}
                </p>
              )}

              {/* 가격 */}
              <div className="border-t border-b border-gray-200 py-6 mb-6">
                <p className="text-gray-600 text-sm mb-2">판매가</p>
                <p className="text-4xl font-bold text-gray-900">
                  {formattedPrice}원
                </p>
              </div>

              {/* 재고 상태 */}
              <div className="mb-8">
                {product.stock > 0 ? (
                  <div>
                    <p className="text-green-600 font-semibold mb-2">
                      ✓ 재고 있음
                    </p>
                    <p className="text-gray-600 text-sm">
                      남은 수량: {product.stock}개
                    </p>
                  </div>
                ) : (
                  <p className="text-red-600 font-semibold">품절됨</p>
                )}
              </div>
            </div>

            {/* 주문 옵션 */}
            <div className="space-y-4">
              {/* 수량 선택 */}
              <div className="flex items-center gap-4">
                <label htmlFor="quantity" className="text-gray-700 font-medium">
                  수량:
                </label>
                <div className="flex items-center border border-gray-300 rounded-lg">
                  <button
                    onClick={() => handleQuantityChange(quantity - 1)}
                    disabled={quantity <= 1}
                    className="px-4 py-2 text-gray-600 hover:bg-gray-100 disabled:opacity-50 disabled:cursor-not-allowed"
                  >
                    −
                  </button>
                  <input
                    id="quantity"
                    type="number"
                    min="1"
                    max={product.stock}
                    value={quantity}
                    onChange={(e) =>
                      handleQuantityChange(parseInt(e.target.value) || 1)
                    }
                    className="w-16 py-2 text-center border-0 outline-none"
                  />
                  <button
                    onClick={() => handleQuantityChange(quantity + 1)}
                    disabled={quantity >= product.stock}
                    className="px-4 py-2 text-gray-600 hover:bg-gray-100 disabled:opacity-50 disabled:cursor-not-allowed"
                  >
                    +
                  </button>
                </div>
              </div>

              {/* 장바구니 추가 버튼 */}
              <button
                onClick={handleAddToCart}
                disabled={product.stock === 0 || isAddingToCart}
                className="w-full bg-blue-500 text-white font-bold py-4 px-6 rounded-lg hover:bg-blue-600 transition-colors disabled:bg-gray-400 disabled:cursor-not-allowed"
              >
                {isAddingToCart
                  ? '추가 중...'
                  : product.stock === 0
                    ? '품절 상품'
                    : '장바구니에 추가'}
              </button>

              {/* 바로 주문하기 버튼 */}
              <button
                onClick={() => {
                  // 주문서 페이지로 이동 (productId와 quantity를 쿼리 파라미터로 전달)
                  router.push(`/checkout?productId=${product.productId}&quantity=${quantity}`)
                }}
                disabled={product.stock === 0}
                className="w-full border-2 border-gray-300 text-gray-700 font-bold py-4 px-6 rounded-lg hover:bg-gray-50 transition-colors disabled:opacity-50 disabled:cursor-not-allowed"
              >
                바로 주문하기
              </button>
            </div>
          </div>
        </div>

        {/* 추가 정보 */}
        <div className="mt-12 bg-white rounded-lg p-8 shadow">
          <h2 className="text-2xl font-bold text-gray-900 mb-6">상품 상세정보</h2>
          <div className="space-y-4 text-gray-600">
            <div className="flex gap-4">
              <span className="font-medium text-gray-900 w-24">상품명</span>
              <span>{product.productName}</span>
            </div>
            <div className="flex gap-4">
              <span className="font-medium text-gray-900 w-24">가격</span>
              <span>{formattedPrice}원</span>
            </div>
            <div className="flex gap-4">
              <span className="font-medium text-gray-900 w-24">재고</span>
              <span>{product.stock}개</span>
            </div>
            {product.description && (
              <div className="flex gap-4">
                <span className="font-medium text-gray-900 w-24">설명</span>
                <span>{product.description}</span>
              </div>
            )}
            <div className="flex gap-4">
              <span className="font-medium text-gray-900 w-24">등록일</span>
              <span>{new Date(product.createdAt).toLocaleDateString('ko-KR')}</span>
            </div>
          </div>
        </div>
      </div>
    </main>
  )
}
