'use client'

import { useEffect, useState } from 'react'
import { useParams, useRouter } from 'next/navigation'
import Link from 'next/link'
import Image from 'next/image'
import {
  OrderResponse,
  getOrder,
} from '@/app/lib/api/order'
import { approvePayment } from '@/app/lib/api/payment'
import { useCheckoutStore } from '@/app/lib/store/checkoutStore'
import { useCartStore } from '@/app/lib/store/cartStore'

/**
 * 주문 완료 페이지
 * 결제 승인 후 주문 정보를 표시하고 다음 단계로 이동
 */
export default function OrderCompletePage() {
  const router = useRouter()
  const params = useParams()
  const orderId = params.id as string

  const [order, setOrder] = useState<OrderResponse | null>(null)
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [isPending, setIsPending] = useState(orderId === 'pending')

  const clearCheckout = useCheckoutStore((state) => state.clearCheckout)
  const clearCart = useCartStore((state) => state.clearCart)

  // 이니시스 인증 응답 처리 (쿼리 파라미터에서 수신)
  useEffect(() => {
    const handleIniciResponse = async () => {
      try {
        // 쿼리파라미터에서 이니시스 응답 확인
        const params = new URLSearchParams(window.location.search)
        const resultCode = params.get('resultCode')
        const authToken = params.get('authToken')
        const authUrl = params.get('authUrl')
        const oid = params.get('oid')
        const resultMsg = params.get('resultMsg')
        const hasError = params.get('error') === 'true'

        console.log('[OrderCompletePage] INICIS 응답 파라미터:', {
          resultCode,
          authToken: authToken ? '***' : null,
          authUrl: authUrl ? '***' : null,
          oid,
          resultMsg,
          hasError,
        })

        // 쿼리 파라미터가 없으면 이니시스 응답이 없는 상태 (일반 주문 조회 모드)
        if (!resultCode && !authToken && !authUrl && !oid) {
          console.log('[OrderCompletePage] 이니시스 응답 없음 - 일반 주문 조회 모드')
          return
        }

        console.log('[OrderCompletePage] pending 상태에서 INICIS 응답 감지됨')

        // 주문 정보를 sessionStorage에서 복원 (processingKey 생성에 필요)
        const paymentDataStr = sessionStorage.getItem('lastPaymentData')
        if (!paymentDataStr) {
          console.error('[OrderCompletePage] lastPaymentData 없음')
          setError('결제 정보를 찾을 수 없습니다.')
          return
        }

        const paymentData = JSON.parse(paymentDataStr)

        // 이미 처리된 요청인지 확인 (중복 승인 방지)
        // ✅ oid 대신 orderNumber 사용 (INICIS에서 oid를 응답에 포함하지 않을 수 있음)
        const processingKey = `inicis_processing_${paymentData.orderNumber}`
        if (sessionStorage.getItem(processingKey)) {
          console.log('[OrderCompletePage] 이미 처리된 이니시스 응답입니다.')
          return
        }

        // 처리 중 플래그 설정
        sessionStorage.setItem(processingKey, 'true')
        console.log('[OrderCompletePage] 처리 중 플래그 설정:', processingKey)
        console.log('[OrderCompletePage] 복원된 결제 정보:', {
          paymentId: paymentData.paymentId,
          orderNumber: paymentData.orderNumber,
          paymentAmount: paymentData.paymentAmount,
          hasOrderSheet: !!paymentData.orderSheet,
        })

        // 에러 확인
        if (hasError) {
          console.warn('[OrderCompletePage] INICIS 인증 실패:', resultMsg)
          setError(resultMsg || '결제 인증에 실패했습니다.')
          sessionStorage.removeItem('lastPaymentData')
          sessionStorage.removeItem(processingKey)
          setIsPending(false)
          return
        }

        // 주문번호가 일치하는지 확인 (oid가 없으면 건너뜀)
        if (oid && oid !== paymentData.orderNumber) {
          console.warn('[OrderCompletePage] 주문번호 불일치:', {
            urlOid: oid,
            storedOrderNumber: paymentData.orderNumber,
          })
        }

        // 인증 성공 여부 확인
        if (resultCode !== '0000' || !authToken || !authUrl) {
          console.warn('[OrderCompletePage] INICIS 응답 이상:', {
            resultCode,
            authToken: !!authToken,
            authUrl: !!authUrl,
          })
          setError(resultMsg || '결제 인증에 실패했습니다.')
          sessionStorage.removeItem('lastPaymentData')
          sessionStorage.removeItem(processingKey)
          setIsPending(false)
          return
        }

        // 결제 승인 API 호출
        console.log('[OrderCompletePage] 승인 API 호출 시작...')
        const approvalResult = await approvePayment({
          paymentId: paymentData.paymentId,
          orderNumber: oid || paymentData.orderNumber,
          paymentAmount: paymentData.paymentAmount,
          paymentMethod: 'CARD',
          pgCompany: 'INICIS',
          totalAmount: paymentData.totalAmount,
          pointAmount: paymentData.pointAmount,
          shippingName: paymentData.shippingName,
          shippingPhone: paymentData.shippingPhone,
          shippingAddress: paymentData.shippingAddress,
          authToken: authToken, // 이니시스 인증 토큰
          authUrl: authUrl, // ✅ 이니시스 승인요청 URL
          orderSheet: paymentData.orderSheet, // ✅ 주문서 데이터 (주문 생성에 필수)
        })

        console.log('[OrderCompletePage] 승인 API 성공:', {
          orderId: approvalResult.orderId,
          orderNumber: approvalResult.orderNumber,
        })

        // sessionStorage 정리
        sessionStorage.removeItem('lastPaymentData')
        sessionStorage.removeItem(processingKey)

        // 장바구니 초기화 (장바구니에서 주문한 경우)
        try {
          await clearCart()
        } catch (cartError) {
          console.warn('장바구니 초기화 실패:', cartError)
        }

        // 주문 완료 페이지로 리다이렉트 (쿼리 파라미터 제거)
        console.log('[OrderCompletePage] 최종 리다이렉트:', `/order-complete/${approvalResult.orderId}`)
        window.location.href = `/order-complete/${approvalResult.orderId}`
      } catch (err) {
        const errorMessage = err instanceof Error ? err.message : '결제 승인 중 오류가 발생했습니다.'
        console.error('[OrderCompletePage] 승인 API 호출 실패:', err)
        setError(errorMessage)
        setIsPending(false)
      }
    }

    console.log('[OrderCompletePage] useEffect 실행, orderId:', orderId)
    // orderId가 pending일 때만 INICIS 응답 처리
    if (orderId === 'pending') {
      // ✅ 비동기 함수는 반드시 .catch()나 try-catch로 처리해야 함
      handleIniciResponse().catch((err) => {
        console.error('[OrderCompletePage] handleIniciResponse 실패:', err)
        setError('결제 승인 중 오류가 발생했습니다.')
        setIsPending(false)
      })
    }
  }, [orderId, clearCheckout])

  // 주문 정보 조회
  useEffect(() => {
    const fetchOrder = async () => {
      try {
        setIsLoading(true)
        setError(null)

        // "pending" 상태면 주문 조회 안 함 (INICIS 인증 후 승인 API 호출 중)
        if (orderId === 'pending') {
          console.log('Pending payment processing...')
          setIsLoading(false)
          return
        }

        // orderId 유효성 검증
        const orderIdNum = parseInt(orderId)
        if (isNaN(orderIdNum) || orderIdNum <= 0) {
          setError('유효하지 않은 주문 ID입니다.')
          return
        }

        console.log(`Fetching order details for orderId: ${orderIdNum}`)
        const orderData = await getOrder(orderIdNum)

        // 주문 데이터 검증
        if (!orderData || !orderData.orderId) {
          setError('주문 정보를 찾을 수 없습니다.')
          return
        }

        // URL 파라미터와 조회된 주문 ID가 일치하는지 확인
        if (orderData.orderId !== orderIdNum) {
          console.warn(
            `Order ID mismatch: URL=${orderIdNum}, Fetched=${orderData.orderId}`
          )
          // 주소표시줄의 orderId와 실제 조회된 orderId가 다르면 올바른 orderId로 리다이렉트
          window.history.replaceState(
            null,
            '',
            `/order-complete/${orderData.orderId}`
          )
        }

        setOrder(orderData)
        console.log('Order fetched successfully:', orderData)

        // 주문 완료 후 체크아웃 스토어 초기화
        clearCheckout()

        // 장바구니 초기화 (장바구니에서 주문한 경우)
        try {
          await clearCart()
        } catch (cartError) {
          console.warn('장바구니 초기화 실패:', cartError)
        }
      } catch (err) {
        const errorMessage =
          err instanceof Error ? err.message : '주문 정보를 불러올 수 없습니다.'
        setError(errorMessage)
        console.error('Failed to fetch order:', err)
      } finally {
        setIsLoading(false)
      }
    }

    if (orderId) {
      fetchOrder()
    }
  }, [orderId, clearCheckout])

  // 로딩 상태
  if (isLoading) {
    return (
      <main className="min-h-screen bg-gray-50 py-8">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="flex justify-center items-center py-24">
            <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-blue-500"></div>
            <span className="ml-3 text-gray-600">
              {isPending ? '결제를 처리하는 중입니다...' : '주문 정보를 불러오는 중...'}
            </span>
          </div>
        </div>
      </main>
    )
  }

  // Pending 상태 (INICIS 콜백 처리 중)
  if (isPending) {
    return (
      <main className="min-h-screen bg-gray-50 py-8">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="flex justify-center items-center py-24">
            <div className="text-center">
              <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-blue-500 mx-auto mb-4"></div>
              <p className="text-gray-600 mb-2">결제 인증을 완료하는 중입니다...</p>
              <p className="text-sm text-gray-500">잠시만 기다려주세요.</p>
            </div>
          </div>
        </div>
      </main>
    )
  }

  // 에러 상태
  if (error || !order) {
    return (
      <main className="min-h-screen bg-gray-50 py-8">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="bg-red-50 border border-red-200 rounded-lg p-8 text-center">
            <h2 className="text-2xl font-bold text-red-800 mb-2">
              오류가 발생했습니다
            </h2>
            <p className="text-red-600 mb-6">
              {error || '주문 정보를 찾을 수 없습니다.'}
            </p>
            <div className="flex gap-4 justify-center">
              <Link
                href="/"
                className="inline-block bg-gray-500 text-white px-6 py-2 rounded-lg hover:bg-gray-600 transition-colors"
              >
                상품 목록으로
              </Link>
              <Link
                href="/mypage"
                className="inline-block bg-blue-500 text-white px-6 py-2 rounded-lg hover:bg-blue-600 transition-colors"
              >
                마이페이지로
              </Link>
            </div>
          </div>
        </div>
      </main>
    )
  }

  return (
    <main className="min-h-screen bg-gray-50 py-8">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        {/* 성공 메시지 */}
        <div className="mb-8 text-center">
          <div className="inline-flex items-center justify-center w-16 h-16 bg-green-100 rounded-full mb-4">
            <svg
              className="w-8 h-8 text-green-600"
              fill="none"
              stroke="currentColor"
              viewBox="0 0 24 24"
            >
              <path
                strokeLinecap="round"
                strokeLinejoin="round"
                strokeWidth={2}
                d="M5 13l4 4L19 7"
              />
            </svg>
          </div>
          <h1 className="text-4xl font-bold text-gray-900 mb-2">
            주문이 완료되었습니다!
          </h1>
          <p className="text-xl text-gray-600 mb-8">
            주문번호: <span className="font-bold">{order.orderNumber}</span>
          </p>
        </div>

        {/* 주문 정보 */}
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          {/* 주문 상세 */}
          <div className="lg:col-span-2 space-y-6">
            {/* 주문 상품 */}
            <div className="bg-white rounded-lg border border-gray-200 overflow-hidden">
              <div className="p-6 border-b border-gray-200">
                <h2 className="text-lg font-bold text-gray-900">주문 상품</h2>
              </div>

              <div className="divide-y divide-gray-200">
                {order.items.map((item) => (
                  <div key={item.productId} className="p-6 flex gap-4">
                    {/* 상품 이미지 */}
                    <div className="flex-shrink-0">
                      <div className="relative w-24 h-24 bg-gray-100 rounded-lg overflow-hidden">
                        {item.imageUrl ? (
                          <Image
                            src={item.imageUrl}
                            alt={item.productName}
                            fill
                            className="object-cover"
                          />
                        ) : (
                          <div className="w-full h-full flex items-center justify-center text-gray-400">
                            <svg
                              className="w-8 h-8"
                              fill="none"
                              stroke="currentColor"
                              viewBox="0 0 24 24"
                            >
                              <path
                                strokeLinecap="round"
                                strokeLinejoin="round"
                                strokeWidth={2}
                                d="M4 16l4.586-4.586a2 2 0 012.828 0L16 16m-2-2l1.586-1.586a2 2 0 012.828 0L20 14m-6-6h.01M6 20h12a2 2 0 002-2V6a2 2 0 00-2-2H6a2 2 0 00-2 2v12a2 2 0 002 2z"
                              />
                            </svg>
                          </div>
                        )}
                      </div>
                    </div>

                    {/* 상품 정보 */}
                    <div className="flex-1 min-w-0">
                      <h3 className="text-sm font-semibold text-gray-900 mb-2">
                        {item.productName}
                      </h3>
                      <div className="space-y-1 text-sm text-gray-600">
                        <p>
                          가격: <span className="font-medium">{item.price.toLocaleString()}원</span>
                        </p>
                        <p>
                          수량: <span className="font-medium">{item.quantity}개</span>
                        </p>
                        <p>
                          소계:{' '}
                          <span className="font-medium text-blue-600">
                            {item.totalPrice.toLocaleString()}원
                          </span>
                        </p>
                      </div>
                    </div>

                    {/* 상태 표시 */}
                    <div className="flex-shrink-0 text-right">
                      <div className="inline-block px-3 py-1 bg-green-100 text-green-800 text-xs font-semibold rounded-full">
                        {item.itemStatus === 'COMPLETED' ? '주문완료' : item.itemStatus}
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            </div>

            {/* 배송지 정보 */}
            <div className="bg-white rounded-lg border border-gray-200 p-6">
              <h2 className="text-lg font-bold text-gray-900 mb-6">배송지 정보</h2>
              <div className="space-y-3">
                <div className="flex justify-between">
                  <span className="text-gray-600">수령인</span>
                  <span className="text-gray-900 font-medium">
                    {order.shippingInfo.shippingName}
                  </span>
                </div>
                <div className="flex justify-between">
                  <span className="text-gray-600">전화번호</span>
                  <span className="text-gray-900 font-medium">
                    {order.shippingInfo.shippingPhone}
                  </span>
                </div>
                <div className="flex justify-between">
                  <span className="text-gray-600">배송지</span>
                  <span className="text-gray-900 font-medium text-right">
                    {order.shippingInfo.shippingAddress}
                  </span>
                </div>
              </div>
            </div>
          </div>

          {/* 결제 요약 */}
          <div className="sticky top-8 h-fit">
            <div className="bg-white rounded-lg border border-gray-200 p-6 space-y-4">
              <h2 className="text-lg font-bold text-gray-900">결제 정보</h2>

              <div className="border-t border-gray-200 pt-4 space-y-3">
                <div className="flex justify-between">
                  <span className="text-gray-600">상품 총액</span>
                  <span className="font-semibold text-gray-900">
                    {order.totalAmount.toLocaleString()}원
                  </span>
                </div>

                <div className="flex justify-between">
                  <span className="text-gray-600">사용 적립금</span>
                  <span className="font-semibold text-red-600">
                    -{order.pointAmount.toLocaleString()}원
                  </span>
                </div>

                <div className="border-t border-gray-200 pt-3 flex justify-between">
                  <span className="text-lg font-bold text-gray-900">결제액</span>
                  <span className="text-2xl font-bold text-blue-600">
                    {order.paymentAmount.toLocaleString()}원
                  </span>
                </div>

                <div className="mt-4 p-3 bg-blue-50 border border-blue-200 rounded text-sm text-blue-700">
                  주문번호 {order.orderNumber}로 {new Date(order.createdAt).toLocaleString('ko-KR')}에 완료되었습니다.
                </div>
              </div>
            </div>
          </div>
        </div>

        {/* 네비게이션 */}
        <div className="mt-12 flex gap-4 justify-center">
          <Link
            href="/"
            className="px-8 py-3 border-2 border-gray-300 text-gray-700 font-semibold rounded-lg hover:bg-gray-50 transition-colors"
          >
            계속 쇼핑하기
          </Link>
          <Link
            href="/mypage"
            className="px-8 py-3 bg-blue-600 text-white font-semibold rounded-lg hover:bg-blue-700 transition-colors"
          >
            마이페이지 (주문 관리)
          </Link>
        </div>
      </div>
    </main>
  )
}
