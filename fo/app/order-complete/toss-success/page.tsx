'use client'

import { useEffect, useState } from 'react'
import { useRouter, useSearchParams } from 'next/navigation'
import { approvePayment } from '@/app/lib/api/payment'
import { useCartStore } from '@/app/lib/store/cartStore'

/**
 * 토스페이먼츠 결제 성공 후 승인 처리 페이지
 *
 * Toss Payments에서 successUrl로 리다이렉트됩니다.
 * 쿼리 파라미터: paymentType, orderId, paymentKey, amount
 *
 * 참고: https://docs.tosspayments.com/guides/v2/payment-widget/integration
 */
export default function TossSuccessPage() {
  const router = useRouter()
  const searchParams = useSearchParams()
  const clearCart = useCartStore((state) => state.clearCart)

  const [isProcessing, setIsProcessing] = useState(true)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    const processPayment = async () => {
      try {
        console.log('🟡 토스페이먼츠 승인 처리 시작')

        // 쿼리 파라미터 추출
        const paymentType = searchParams.get('paymentType')
        const orderId = searchParams.get('orderId')
        const paymentKey = searchParams.get('paymentKey')
        const amount = searchParams.get('amount')

        console.log('🟡 쿼리 파라미터:', { paymentType, orderId, paymentKey, amount })

        if (!paymentKey || !orderId || !amount) {
          throw new Error('결제 정보가 불완전합니다. (paymentKey, orderId, amount 중 누락)')
        }

        // sessionStorage에서 결제 데이터 복원
        const lastPaymentDataStr = sessionStorage.getItem('lastPaymentData')
        if (!lastPaymentDataStr) {
          throw new Error('결제 정보를 찾을 수 없습니다.')
        }

        const lastPaymentData = JSON.parse(lastPaymentDataStr)
        console.log('🟡 복원된 결제 데이터:', lastPaymentData)

        // Backend 승인 API 호출
        console.log('🟡 Backend 승인 API 호출 시작')

        const approvalResult = await approvePayment({
          paymentId: lastPaymentData.paymentId,
          pgCompany: 'TOSS_PAY',
          paymentMethod: paymentType || 'CARD',
          totalAmount: lastPaymentData.totalAmount,
          pointAmount: lastPaymentData.pointAmount,
          paymentAmount: lastPaymentData.paymentAmount,
          orderNumber: lastPaymentData.orderNumber,
          authToken: paymentKey, // 토스페이먼츠 paymentKey
          orderId: orderId, // 토스페이먼츠 orderId
          shippingName: lastPaymentData.shippingName,
          shippingPhone: lastPaymentData.shippingPhone,
          shippingAddress: lastPaymentData.shippingAddress,
          orderSheet: lastPaymentData.orderSheet,
        })

        console.log('🟢 토스페이먼츠 결제 승인 완료:', approvalResult)

        // 장바구니 초기화 (장바구니에서 주문한 경우)
        try {
          await clearCart()
        } catch (cartError) {
          console.warn('장바구니 초기화 실패:', cartError)
        }

        // 성공 페이지로 리다이렉트
        router.push(`/order-complete/${approvalResult.orderId}`)
      } catch (err) {
        const errorMessage =
          err instanceof Error ? err.message : '결제 승인 중 오류가 발생했습니다.'
        console.error('🔴 토스페이먼츠 결제 승인 오류:', err)
        setError(errorMessage)
        setIsProcessing(false)
      }
    }

    processPayment()
  }, [searchParams, router])

  if (isProcessing) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-gray-50">
        <div className="text-center">
          <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-blue-500 mx-auto mb-4"></div>
          <p className="text-gray-600">결제를 처리하는 중입니다...</p>
          <p className="text-sm text-gray-500 mt-2">잠시만 기다려주세요.</p>
        </div>
      </div>
    )
  }

  if (error) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-gray-50">
        <div className="bg-white rounded-lg shadow-lg p-8 max-w-md w-full">
          <div className="text-center">
            <h2 className="text-xl font-bold text-red-600 mb-2">결제 처리 실패</h2>
            <p className="text-gray-600 mb-6">{error}</p>
            <button
              onClick={() => router.push('/checkout')}
              className="w-full bg-blue-600 text-white py-2 rounded-lg hover:bg-blue-700 transition-colors"
            >
              결제 페이지로 돌아가기
            </button>
          </div>
        </div>
      </div>
    )
  }

  return null
}
