'use client'

import { useEffect, useState } from 'react'
import ProductCard from './components/product/ProductCard'
import Pagination from './components/product/Pagination'
import { Product, ProductListResponse, getProducts } from './lib/api/product'

export default function Home() {
  const [products, setProducts] = useState<Product[]>([])
  const [currentPage, setCurrentPage] = useState(0)
  const [pageSize] = useState(20)
  const [totalPages, setTotalPages] = useState(0)
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  // 상품 목록 조회
  useEffect(() => {
    const fetchProducts = async () => {
      try {
        setIsLoading(true)
        setError(null)

        const response: ProductListResponse = await getProducts(
          currentPage,
          pageSize
        )

        setProducts(response.products)
        setTotalPages(response.totalPages)
      } catch (err) {
        const errorMessage =
          err instanceof Error
            ? err.message
            : '상품 목록을 불러올 수 없습니다.'
        setError(errorMessage)
        console.error('Failed to fetch products:', err)
      } finally {
        setIsLoading(false)
      }
    }

    fetchProducts()
  }, [currentPage, pageSize])

  const handlePageChange = (page: number) => {
    setCurrentPage(page)
    // 페이지 변경 시 스크롤을 상단으로
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  return (
    <main className="min-h-screen bg-gray-50">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-12">
        {/* 페이지 제목 */}
        <div className="mb-12">
          <h1 className="text-4xl font-bold text-gray-900 mb-4">상품 목록</h1>
          <p className="text-gray-600 text-lg">
            우리가 준비한 다양한 상품들을 만나보세요
          </p>
        </div>

        {/* 로딩 상태 */}
        {isLoading && (
          <div className="flex justify-center items-center py-12">
            <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-blue-500"></div>
            <span className="ml-3 text-gray-600">상품을 불러오는 중...</span>
          </div>
        )}

        {/* 에러 상태 */}
        {error && !isLoading && (
          <div className="bg-red-50 border border-red-200 rounded-lg p-4 text-red-800 mb-8">
            <p className="font-semibold">오류가 발생했습니다</p>
            <p className="text-sm mt-1">{error}</p>
          </div>
        )}

        {/* 상품이 없는 경우 */}
        {!isLoading && !error && products.length === 0 && (
          <div className="text-center py-12">
            <p className="text-gray-500 text-lg">상품이 없습니다.</p>
          </div>
        )}

        {/* 상품 목록 */}
        {!isLoading && !error && products.length > 0 && (
          <>
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-6 mb-12">
              {products.map((product) => (
                <ProductCard key={product.productId} product={product} />
              ))}
            </div>

            {/* 페이지네이션 */}
            {totalPages > 1 && (
              <Pagination
                currentPage={currentPage}
                totalPages={totalPages}
                onPageChange={handlePageChange}
              />
            )}
          </>
        )}
      </div>
    </main>
  )
}
