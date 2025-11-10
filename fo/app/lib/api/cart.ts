import { apiRequest } from './auth'

/**
 * 장바구니 아이템 정보
 */
export interface CartItem {
  cartItemId: number
  productId: number
  productName: string
  quantity: number
  unitPrice: number
  totalPrice: number
  stock: number
  imageUrl: string
}

/**
 * 장바구니 응답
 */
export interface CartResponse {
  cartId: number
  cartItems: CartItem[]
  totalPrice: number
  itemCount: number
}

/**
 * 장바구니 조회
 * @returns 장바구니 정보
 */
export async function getCart(): Promise<CartResponse> {
  return apiRequest<CartResponse>('/carts', {
    method: 'GET',
  })
}

/**
 * 장바구니에 상품 추가
 * @param productId 상품 ID
 * @param quantity 수량
 * @returns 업데이트된 장바구니 정보
 */
export async function addToCart(
  productId: number,
  quantity: number
): Promise<CartResponse> {
  return apiRequest<CartResponse>('/carts/items', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    body: JSON.stringify({
      productId,
      quantity,
    }),
  })
}

/**
 * 장바구니 아이템 수량 수정
 * @param cartItemId 장바구니 아이템 ID
 * @param quantity 변경할 수량
 * @returns 업데이트된 장바구니 정보
 */
export async function updateCartItem(
  cartItemId: number,
  quantity: number
): Promise<CartResponse> {
  return apiRequest<CartResponse>(`/carts/items/${cartItemId}`, {
    method: 'PUT',
    headers: {
      'Content-Type': 'application/json',
    },
    body: JSON.stringify({
      quantity,
    }),
  })
}

/**
 * 장바구니 아이템 삭제
 * @param cartItemId 장바구니 아이템 ID
 * @returns 업데이트된 장바구니 정보
 */
export async function deleteCartItem(
  cartItemId: number
): Promise<CartResponse> {
  return apiRequest<CartResponse>(`/carts/items/${cartItemId}`, {
    method: 'DELETE',
  })
}

/**
 * 장바구니 전체 비우기
 * @returns 비워진 장바구니 정보
 */
export async function clearCart(): Promise<CartResponse> {
  return apiRequest<CartResponse>('/carts', {
    method: 'DELETE',
  })
}
