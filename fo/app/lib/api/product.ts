import { apiRequest } from './auth'

export interface Product {
  productId: number
  productName: string
  price: number
  stock: number
  description: string
  imageUrl: string
  createdAt: string
}

export interface ProductListResponse {
  products: Product[]
  totalCount: number
  page: number
  size: number
  totalPages: number
}

/**
 * 상품 목록 조회
 * @param page 페이지 번호 (0-based)
 * @param size 페이지당 상품 개수
 * @returns 상품 목록 응답
 */
export async function getProducts(
  page: number = 0,
  size: number = 20
): Promise<ProductListResponse> {
  return apiRequest<ProductListResponse>(`/products?page=${page}&size=${size}`, {
    method: 'GET',
  })
}

/**
 * 상품 상세 조회
 * @param productId 상품 ID
 * @returns 상품 정보
 */
export async function getProductById(productId: number): Promise<Product> {
  return apiRequest<Product>(`/products/${productId}`, {
    method: 'GET',
  })
}
