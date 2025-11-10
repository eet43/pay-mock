'use client'

import { create } from 'zustand'
import {
  OrderItem,
  OrderSheetResponse,
  MemberInfo,
  createOrderSheet as createOrderSheetAPI,
  CreateOrderSheetRequest,
} from '@/app/lib/api/order'

/**
 * 주문서 상태 (메모리에만 임시 저장)
 */
interface CheckoutState {
  // 주문 데이터
  items: OrderItem[]
  totalAmount: number
  availablePoints: number
  memberInfo: MemberInfo | null

  // 배송지 정보 (기본값: memberInfo)
  shippingName: string
  shippingPhone: string
  shippingAddress: string

  // 적립금 사용액
  pointAmount: number

  // 최종 결제액 (자동 계산: totalAmount - pointAmount)
  paymentAmount: number

  // 결제 수단 선택
  paymentMethod: 'CARD' | 'POINT' | null
  paymentStatus: 'pending' | 'processing' | 'completed' | 'failed'

  // 상태 관리
  isLoading: boolean
  error: string | null

  // 액션들
  fetchOrderSheet: (request: CreateOrderSheetRequest) => Promise<void>
  setShippingInfo: (name: string, phone: string, address: string) => void
  setPointAmount: (amount: number) => void
  setPaymentMethod: (method: 'CARD' | 'POINT') => void
  setPaymentStatus: (status: 'pending' | 'processing' | 'completed' | 'failed') => void
  clearCheckout: () => void
  setError: (error: string | null) => void
}

/**
 * 주문서 상태 관리 Store (Zustand)
 */
export const useCheckoutStore = create<CheckoutState>((set) => ({
  // 초기 상태
  items: [],
  totalAmount: 0,
  availablePoints: 0,
  memberInfo: null,

  shippingName: '',
  shippingPhone: '',
  shippingAddress: '',

  pointAmount: 0,
  paymentAmount: 0,

  paymentMethod: null,
  paymentStatus: 'pending',

  isLoading: false,
  error: null,

  /**
   * 주문서 데이터 조회 (장바구니 또는 상품 선택)
   */
  fetchOrderSheet: async (request: CreateOrderSheetRequest) => {
    try {
      set({ isLoading: true, error: null })
      const response = await createOrderSheetAPI(request)

      // 배송지 정보 기본값으로 회원 정보 설정
      set({
        items: response.items,
        totalAmount: response.totalAmount,
        availablePoints: response.availablePoints,
        memberInfo: response.memberInfo,

        // 배송지 정보 초기화 (회원 정보 기본값)
        shippingName: response.memberInfo.name,
        shippingPhone: response.memberInfo.phone,
        shippingAddress: response.memberInfo.address,

        pointAmount: 0,
        paymentAmount: response.totalAmount, // 초기: 적립금 사용 없음
      })
    } catch (error) {
      const errorMessage =
        error instanceof Error
          ? error.message
          : '주문서 조회에 실패했습니다.'
      set({ error: errorMessage })
      console.error('Failed to fetch order sheet:', error)
      throw error
    } finally {
      set({ isLoading: false })
    }
  },

  /**
   * 배송지 정보 변경
   */
  setShippingInfo: (name: string, phone: string, address: string) => {
    set({
      shippingName: name,
      shippingPhone: phone,
      shippingAddress: address,
    })
  },

  /**
   * 사용할 적립금 설정 (자동으로 결제액 재계산)
   */
  setPointAmount: (amount: number) => {
    set((state) => ({
      pointAmount: amount,
      paymentAmount: Math.max(0, state.totalAmount - amount),
    }))
  },

  /**
   * 결제 수단 선택
   */
  setPaymentMethod: (method: 'CARD' | 'POINT') => {
    set({ paymentMethod: method })
  },

  /**
   * 결제 상태 설정
   */
  setPaymentStatus: (status: 'pending' | 'processing' | 'completed' | 'failed') => {
    set({ paymentStatus: status })
  },

  /**
   * 주문서 초기화 (주문 완료 후)
   */
  clearCheckout: () => {
    set({
      items: [],
      totalAmount: 0,
      availablePoints: 0,
      memberInfo: null,
      shippingName: '',
      shippingPhone: '',
      shippingAddress: '',
      pointAmount: 0,
      paymentAmount: 0,
      paymentMethod: null,
      paymentStatus: 'pending',
      error: null,
    })
  },

  /**
   * 에러 상태 설정
   */
  setError: (error: string | null) => set({ error }),
}))
