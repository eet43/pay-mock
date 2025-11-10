'use client'

import Link from 'next/link'
import { Product } from '@/app/lib/api/product'

interface ProductCardProps {
  product: Product
}

export default function ProductCard({ product }: ProductCardProps) {
  // 가격 포맷팅 (천 단위 구분)
  const formattedPrice = product.price.toLocaleString('ko-KR')

  return (
    <Link href={`/products/${product.productId}`}>
      <div className="bg-white rounded-lg overflow-hidden hover:shadow-lg transition-shadow duration-300 cursor-pointer h-full flex flex-col">
        {/* 상품 이미지 */}
        <div className="relative w-full aspect-square bg-gray-200 overflow-hidden">
          <img
            src={product.imageUrl}
            alt={product.productName}
            className="w-full h-full object-cover hover:scale-105 transition-transform duration-300"
            onError={(e) => {
              const target = e.target as HTMLImageElement
              target.src = 'data:image/svg+xml,%3Csvg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 400 400"%3E%3Crect fill="%23f0f0f0" width="400" height="400"/%3E%3Ctext x="50%25" y="50%25" text-anchor="middle" dy=".3em" fill="%23999" font-size="48"%3ENo Image%3C/text%3E%3C/svg%3E'
            }}
          />
        </div>

        {/* 상품 정보 */}
        <div className="p-4 flex-1 flex flex-col justify-between">
          {/* 상품명 */}
          <div className="mb-2">
            <h3 className="text-gray-900 font-semibold text-base line-clamp-2 hover:text-blue-600">
              {product.productName}
            </h3>
          </div>

          {/* 상품 설명 */}
          {product.description && (
            <p className="text-gray-600 text-sm line-clamp-2 mb-3">
              {product.description}
            </p>
          )}

          {/* 재고 상태 */}
          <div className="mb-3">
            {product.stock > 0 ? (
              <span className="text-gray-500 text-xs">재고: {product.stock}개</span>
            ) : (
              <span className="text-red-500 text-xs font-semibold">품절</span>
            )}
          </div>

          {/* 가격 */}
          <div className="pt-3 border-t border-gray-200">
            <p className="text-gray-900 font-bold text-lg">{formattedPrice}원</p>
          </div>
        </div>
      </div>
    </Link>
  )
}
