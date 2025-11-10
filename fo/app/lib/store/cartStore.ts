'use client'

import { create } from 'zustand'
import {
  CartItem,
  CartResponse,
  getCart,
  addToCart as addToCartAPI,
  updateCartItem as updateCartItemAPI,
  deleteCartItem as deleteCartItemAPI,
  clearCart as clearCartAPI,
} from '@/app/lib/api/cart'

/**
 * 장바구니 상태 타입
 */
interface CartState {
  cartId: number | null
  cartItems: CartItem[]
  totalPrice: number
  itemCount: number
  isLoading: boolean
  error: string | null

  // 액션들
  fetchCart: () => Promise<void>
  addToCart: (productId: number, quantity: number) => Promise<void>
  updateQuantity: (cartItemId: number, quantity: number) => Promise<void>
  removeItem: (cartItemId: number) => Promise<void>
  clearCart: () => Promise<void>
  setError: (error: string | null) => void
}

/**
 * 장바구니 상태 관리 Store (Zustand)
 */
export const useCartStore = create<CartState>((set) => ({
  cartId: null,
  cartItems: [],
  totalPrice: 0,
  itemCount: 0,
  isLoading: false,
  error: null,

  /**
   * 장바구니 조회
   */
  fetchCart: async () => {
    try {
      set({ isLoading: true, error: null })
      const response = await getCart()
      set({
        cartId: response.cartId,
        cartItems: response.cartItems,
        totalPrice: response.totalPrice,
        itemCount: response.itemCount,
      })
    } catch (error) {
      const errorMessage =
        error instanceof Error ? error.message : '장바구니 조회에 실패했습니다.'
      set({ error: errorMessage })
      console.error('Failed to fetch cart:', error)
    } finally {
      set({ isLoading: false })
    }
  },

  /**
   * 장바구니에 상품 추가
   */
  addToCart: async (productId: number, quantity: number) => {
    try {
      set({ error: null })
      const response = await addToCartAPI(productId, quantity)
      set({
        cartId: response.cartId,
        cartItems: response.cartItems,
        totalPrice: response.totalPrice,
        itemCount: response.itemCount,
      })
    } catch (error) {
      const errorMessage =
        error instanceof Error
          ? error.message
          : '장바구니 추가에 실패했습니다.'
      set({ error: errorMessage })
      throw error
    }
  },

  /**
   * 장바구니 아이템 수량 수정
   */
  updateQuantity: async (cartItemId: number, quantity: number) => {
    try {
      set({ error: null })
      const response = await updateCartItemAPI(cartItemId, quantity)
      set({
        cartItems: response.cartItems,
        totalPrice: response.totalPrice,
        itemCount: response.itemCount,
      })
    } catch (error) {
      const errorMessage =
        error instanceof Error ? error.message : '수량 수정에 실패했습니다.'
      set({ error: errorMessage })
      throw error
    }
  },

  /**
   * 장바구니 아이템 삭제
   */
  removeItem: async (cartItemId: number) => {
    try {
      set({ error: null })
      const response = await deleteCartItemAPI(cartItemId)
      set({
        cartItems: response.cartItems,
        totalPrice: response.totalPrice,
        itemCount: response.itemCount,
      })
    } catch (error) {
      const errorMessage =
        error instanceof Error ? error.message : '아이템 삭제에 실패했습니다.'
      set({ error: errorMessage })
      throw error
    }
  },

  /**
   * 장바구니 전체 비우기
   */
  clearCart: async () => {
    try {
      set({ error: null })
      const response = await clearCartAPI()
      set({
        cartItems: response.cartItems,
        totalPrice: response.totalPrice,
        itemCount: response.itemCount,
      })
    } catch (error) {
      const errorMessage =
        error instanceof Error
          ? error.message
          : '장바구니 비우기에 실패했습니다.'
      set({ error: errorMessage })
      throw error
    }
  },

  /**
   * 에러 상태 설정
   */
  setError: (error: string | null) => set({ error }),
}))
