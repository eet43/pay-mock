'use client'

import { useEffect, useState } from 'react'
import { useRouter, useSearchParams } from 'next/navigation'
import { approvePayment } from '@/app/lib/api/payment'

/**
 * 토스페이 결제 승인 처리 페이지
 *
 * 토스페이 결제 완료 후 이 페이지로 이동합니다.
 * 쿼리 파라미터에서 txId, orderNo를 받아
 * Backend 승인 API를 호출합니다.
 *
 * 참고: https://docs-pay.toss.im/reference/normal/create
 */
export default function TossPendingPage() {
  const router = useRouter()
  const searchParams = useSearchParams()

  const [isProcessing, setIsProcessing] = useState(true)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    const processPayment = async () => {
      try {
        console.log('🟡 토스페이 승인 처리 시작')

        // 쿼리 파라미터 추출 (공식 API의 파라미터명: txId, orderNo)
        const txId = searchParams.get('txId')
        const orderNo = searchParams.get('orderNo')
        const amount = searchParams.get('amount')

        console.log('🟡 쿼리 파라미터:', { txId, orderNo, amount })

        if (!txId || !orderNo) {
          throw new Error('결제 정보가 불완전합니다. (txId 또는 orderNo 누락)')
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
          paymentMethod: 'CARD',
          totalAmount: lastPaymentData.totalAmount,
          pointAmount: lastPaymentData.pointAmount,
          paymentAmount: lastPaymentData.paymentAmount,
          orderNumber: lastPaymentData.orderNumber,
          authToken: txId, // 토스페이 txId (거래번호)
          transactionId: orderNo, // 토스페이 orderNo (주문번호)
          shippingName: lastPaymentData.shippingName,
          shippingPhone: lastPaymentData.shippingPhone,
          shippingAddress: lastPaymentData.shippingAddress,
          orderSheet: lastPaymentData.orderSheet,
        })

        console.log('🟢 토스페이 결제 승인 완료:', approvalResult)

        // 성공 페이지로 리다이렉트
        router.push(`/order-complete/${approvalResult.orderId}`)
      } catch (err) {
        const errorMessage =
          err instanceof Error ? err.message : '결제 승인 중 오류가 발생했습니다.'
        console.error('🔴 토스페이 결제 승인 오류:', err)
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
