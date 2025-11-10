import { apiRequest } from './auth'

/**
 * 결제 API 클라이언트
 */

export interface PreparePaymentRequest {
  paymentAmount: number
  paymentMethod: 'CARD' | 'POINT'
  merchantId: string
  goodName: string
  buyerName: string
  buyerEmail: string
  buyerPhone: string
  totalAmount: number
  pointAmount: number
  shippingName: string
  shippingPhone: string
  shippingAddress: string
  returnUrl: string
}

export interface PreparePaymentResponse {
  paymentId: string
  totalAmount: number
  pointAmount: number
  paymentAmount: number
  paymentMethod: string
  pgCompany: string // INICIS, TOSS_PAY, POINT
  mid?: string // 토스페이 clientKey 또는 이니시스 상점 ID

  // ===== 이니시스 필드 =====
  signature?: string // 이니시스 서명
  verification?: string // 이니시스 검증
  mKey?: string // 이니시스 mKey
  timestamp?: number // 타임스탬프

  // ===== 토스페이 필드 =====
  clientKey?: string // 토스페이 Client Key (공개키)

  // ===== 기타 =====
  pgConfig?: {
    merchantId: string
    clientKey: string
    orderName: string
    successUrl: string
    failUrl: string
    cancelUrl: string
    paymentModuleUrl: string
  }
  createdAt?: string
}

export interface ApprovePaymentRequest {
  paymentId: string
  paymentKey?: string
  orderNumber: string
  paymentAmount: number
  paymentMethod: 'CARD' | 'POINT'
  pgCompany: string
  totalAmount: number
  pointAmount: number
  authToken?: string // 이니시스 인증 토큰
  authUrl?: string // 이니시스 승인요청 URL
  pgPaymentId?: string
  transactionId?: string
  shippingName: string
  shippingPhone: string
  shippingAddress: string
  orderSheet?: any // 주문서 데이터 (주문 생성에 필요)
}

export interface ApprovePaymentResponse {
  orderId: number
  orderNumber: string
  paymentStatus: string
  totalAmount: number
  pointAmount: number
  paymentAmount: number
  pgPaymentId: string
  paidAt: string
}

/**
 * 결제 준비 (결제 위젯 초기화)
 * POST /api/payments/ready
 */
export async function preparePayment(request: PreparePaymentRequest): Promise<PreparePaymentResponse> {
  try {
    return await apiRequest<PreparePaymentResponse>('/payments/ready', {
      method: 'POST',
      body: JSON.stringify({
        totalAmount: request.totalAmount,
        pointAmount: request.pointAmount,
        paymentAmount: request.paymentAmount,
        paymentMethod: request.paymentMethod,
        pgCompany: null, // null이면 자동 선택
        merchantId: request.merchantId,
        goodName: request.goodName,
        buyerName: request.buyerName,
        buyerEmail: request.buyerEmail,
        buyerPhone: request.buyerPhone,
        memberEmail: request.buyerEmail,
        memberPhone: request.buyerPhone,
        returnUrl: request.returnUrl,
      }),
    })
  } catch (error) {
    console.error('Payment preparation error:', error)
    throw new Error(error instanceof Error ? error.message : '결제 준비 중 오류가 발생했습니다.')
  }
}

/**
 * 결제 승인 (최종 결제 처리)
 * POST /api/payments/approve
 */
export async function approvePayment(request: ApprovePaymentRequest): Promise<ApprovePaymentResponse> {
  try {
    return await apiRequest<ApprovePaymentResponse>('/payments/approve', {
      method: 'POST',
      body: JSON.stringify({
        paymentId: request.paymentId,
        pgPaymentId: request.pgPaymentId || request.paymentKey,
        pgCompany: request.pgCompany,
        paymentMethod: request.paymentMethod,
        totalAmount: request.totalAmount,
        pointAmount: request.pointAmount,
        paymentAmount: request.paymentAmount,
        merchantId: request.orderNumber,
        authToken: request.authToken,
        authUrl: request.authUrl, // ✅ 이니시스 승인요청 URL 추가
        transactionId: request.transactionId,
        orderSheet: request.orderSheet, // ✅ 주문서 데이터 포함 (주문 생성에 필요)
      }),
    })
  } catch (error) {
    console.error('Payment approval error:', error)
    throw new Error(error instanceof Error ? error.message : '결제 승인 중 오류가 발생했습니다.')
  }
}

/**
 * 결제 내역 조회
 * GET /api/payments?page=0&size=20
 */
export async function getPayments(page: number = 0, size: number = 20) {
  try {
    return await apiRequest(
      `/payments?page=${page}&size=${size}`,
      {
        method: 'GET',
      }
    )
  } catch (error) {
    console.error('Get payments error:', error)
    throw new Error(error instanceof Error ? error.message : '결제 내역 조회 중 오류가 발생했습니다.')
  }
}

/**
 * 결제 상세 조회
 * GET /api/payments/{paymentId}?paymentMethod=CARD
 */
export async function getPaymentById(paymentId: string, paymentMethod: string) {
  try {
    return await apiRequest(
      `/payments/${paymentId}?paymentMethod=${paymentMethod}`,
      {
        method: 'GET',
      }
    )
  } catch (error) {
    console.error('Get payment error:', error)
    throw new Error(error instanceof Error ? error.message : '결제 정보 조회 중 오류가 발생했습니다.')
  }
}
