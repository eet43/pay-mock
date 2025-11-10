import { apiRequest } from './auth'

/**
 * 주문 상품 정보
 */
export interface OrderItem {
  orderItemId: number | null
  productId: number
  productName: string
  price: number
  quantity: number
  totalPrice: number
  stock: number
  imageUrl: string
  itemStatus?: string
}

/**
 * 회원 정보 (주문서용)
 */
export interface MemberInfo {
  memberId: number
  name: string
  phone: string
  address: string
}

/**
 * 주문서 응답 (DB 저장 X)
 */
export interface OrderSheetResponse {
  cartId: number | null
  items: OrderItem[]
  totalAmount: number
  availablePoints: number
  memberInfo: MemberInfo
}

/**
 * 주문서 생성 요청 (장바구니)
 */
export interface CreateOrderSheetRequest {
  cartItemIds?: number[]
  productId?: number
  quantity?: number
}

/**
 * 주문 응답
 */
export interface OrderResponse {
  orderId: number
  orderNumber: string
  totalAmount: number
  pointAmount: number
  paymentAmount: number
  orderStatus: string
  items: OrderItem[]
  shippingInfo: {
    shippingName: string
    shippingPhone: string
    shippingAddress: string
  }
  createdAt: string
}

/**
 * 주문 목록 응답
 */
export interface OrderListResponse {
  orders: OrderResponse[]
  totalCount: number
  page: number
  size: number
  totalPages: number
}

/**
 * 부분취소 요청
 */
export interface CancelOrderItemRequest {
  orderItemIds: number[]
  cancelReason?: string
}

/**
 * 주문서 생성 (조회만, DB 저장 X)
 * @param request 주문서 생성 요청 (cartItemIds 또는 productId+quantity)
 * @returns 주문서 정보
 */
export async function createOrderSheet(
  request: CreateOrderSheetRequest
): Promise<OrderSheetResponse> {
  return apiRequest<OrderSheetResponse>('/orders/sheet', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    body: JSON.stringify(request),
  })
}

/**
 * 주문 상세 조회
 * @param orderId 주문 ID
 * @returns 주문 상세 정보
 */
export async function getOrder(orderId: number): Promise<OrderResponse> {
  return apiRequest<OrderResponse>(`/orders/${orderId}`, {
    method: 'GET',
  })
}

/**
 * 주문 목록 조회 (마이페이지용, 페이징)
 * @param page 페이지 번호 (0-based)
 * @param size 페이지당 아이템 수
 * @returns 주문 목록
 */
export async function getOrders(
  page: number = 0,
  size: number = 20
): Promise<OrderListResponse> {
  return apiRequest<OrderListResponse>(
    `/orders?page=${page}&size=${size}`,
    {
      method: 'GET',
    }
  )
}

/**
 * 주문 부분취소 (상품별)
 * @param orderId 주문 ID
 * @param request 취소 요청
 * @returns 취소 결과
 */
export async function cancelOrderItems(
  orderId: number,
  request: CancelOrderItemRequest
): Promise<{ message: string }> {
  return apiRequest<{ message: string }>(
    `/orders/${orderId}/cancel-items`,
    {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
      },
      body: JSON.stringify(request),
    }
  )
}

/**
 * 주문 전체취소 (모든 상품 취소)
 * @param orderId 주문 ID
 * @returns 취소 결과
 */
export async function cancelOrderAll(
  orderId: number
): Promise<{ message: string }> {
  return apiRequest<{ message: string }>(
    `/orders/${orderId}/cancel-all`,
    {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
      },
    }
  )
}
