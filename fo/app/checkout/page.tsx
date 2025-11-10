'use client'

import { useEffect, useState } from 'react'
import { useRouter, useSearchParams } from 'next/navigation'
import Link from 'next/link'
import OrderItemsList from '@/app/components/checkout/OrderItemsList'
import CheckoutMemberInfo from '@/app/components/checkout/CheckoutMemberInfo'
import CheckoutShippingInfo from '@/app/components/checkout/CheckoutShippingInfo'
import OrderSummary from '@/app/components/checkout/OrderSummary'
import PaymentMethodSelect from '@/app/components/checkout/PaymentMethodSelect'
import { useCheckoutStore } from '@/app/lib/store/checkoutStore'
import { useCartStore } from '@/app/lib/store/cartStore'
import { preparePayment, approvePayment } from '@/app/lib/api/payment'

/**
 * 주order서 페이지
 * 장바구니 또는 상품상세에서 선택한 상품의 주문서를 표시
 * 디자인: docs/reference/design/order.png 참고
 */
export default function CheckoutPage() {
  const router = useRouter()
  const searchParams = useSearchParams()

  const isLoading = useCheckoutStore((state) => state.isLoading)
  const error = useCheckoutStore((state) => state.error)
  const items = useCheckoutStore((state) => state.items)
  const totalAmount = useCheckoutStore((state) => state.totalAmount)
  const pointAmount = useCheckoutStore((state) => state.pointAmount)
  const paymentAmount = useCheckoutStore((state) => state.paymentAmount)
  const shippingName = useCheckoutStore((state) => state.shippingName)
  const shippingPhone = useCheckoutStore((state) => state.shippingPhone)
  const shippingAddress = useCheckoutStore((state) => state.shippingAddress)
  const memberInfo = useCheckoutStore((state) => state.memberInfo)
  const paymentMethod = useCheckoutStore((state) => state.paymentMethod)
  const setPaymentStatus = useCheckoutStore((state) => state.setPaymentStatus)
  const fetchOrderSheet = useCheckoutStore((state) => state.fetchOrderSheet)
  const clearCheckout = useCheckoutStore((state) => state.clearCheckout)

  // 장바구니 store에서 clearCart 가져오기
  const clearCart = useCartStore((state) => state.clearCart)

  const [isInitialized, setIsInitialized] = useState(false)
  const [isProcessing, setIsProcessing] = useState(false)
  const [sdkReady, setSdkReady] = useState(false)

  // SDK 로드 상태 확인
  useEffect(() => {
    const checkSDKReady = () => {
      const hasTossPayments = !!(window as any).TossPayments
      const hasIniciSDK = !!(window as any).INIStdPay

      if (hasTossPayments) {
        console.log('✅ TossPayments SDK 로드됨')
      } else {
        console.log('⏳ TossPayments SDK 로드 중...')
      }

      if (hasIniciSDK) {
        console.log('✅ INIStdPay SDK 로드됨')
      } else {
        console.log('⏳ INIStdPay SDK 로드 중...')
      }

      if (hasTossPayments && hasIniciSDK) {
        setSdkReady(true)
        console.log('🟢 모든 SDK 로드 완료')
      }
    }

    // 페이지 로드 직후 확인
    checkSDKReady()

    // 1초 후 다시 확인 (SDK 로드 지연 대비)
    const timer = setTimeout(checkSDKReady, 1000)

    return () => clearTimeout(timer)
  }, [])

  // 페이지 진입 시 주문서 조회
  useEffect(() => {
    const initializeCheckout = async () => {
      try {
        // 쿼리 파라미터에서 요청 데이터 추출
        const cartItemIds = searchParams.get('cartItemIds')
        const productId = searchParams.get('productId')
        const quantity = searchParams.get('quantity')

        if (cartItemIds) {
          // 장바구니 선택 주문
          const ids = cartItemIds.split(',').map((id) => parseInt(id, 10))
          await fetchOrderSheet({ cartItemIds: ids })
        } else if (productId && quantity) {
          // 상품상세 바로주문
          await fetchOrderSheet({
            productId: parseInt(productId, 10),
            quantity: parseInt(quantity, 10),
          })
        } else {
          // 요청 데이터 없음
          throw new Error('주문 정보가 없습니다.')
        }

        setIsInitialized(true)
      } catch (err) {
        const errorMessage =
          err instanceof Error ? err.message : '주문서 조회에 실패했습니다.'
        console.error('Failed to initialize checkout:', err)
        // 에러 상태는 useCheckoutStore에서 처리
      }
    }

    initializeCheckout()
  }, [fetchOrderSheet, searchParams])


  // 결제 준비 (공통 로직)
  const handlePaymentReady = async (onPaymentReady: (data: any) => Promise<void>) => {
    try {
      // 1. 폼 검증
      if (!shippingName || !shippingPhone || !shippingAddress) {
        alert('배송지 정보를 입력해주세요.')
        return
      }

      if (!paymentMethod) {
        alert('결제 수단을 선택해주세요.')
        return
      }

      if (totalAmount < 100) {
        alert('최소 결제액(100원)을 확인해주세요.')
        return
      }

      setIsProcessing(true)
      setPaymentStatus('processing')

      // 2. 주문번호 생성 (Inicis 호환: '-' 제거)
      const orderNumber = `ORD${new Date().toISOString().slice(0, 10).replace(/-/g, '')}${Math.floor(Math.random() * 10000)
        .toString()
        .padStart(4, '0')}`

      // 3. 결제 방식 결정: 포인트 금액 == 결제 금액이면 포인트 결제, 아니면 카드 결제
      const isPointPayment = pointAmount > 0 && pointAmount === totalAmount
      const actualPaymentMethod = isPointPayment ? 'POINT' : 'CARD'

      // 4. 결제 준비 API 호출
      const preparedPayment = await preparePayment({
        paymentAmount: isPointPayment ? pointAmount : paymentAmount,
        paymentMethod: actualPaymentMethod,
        merchantId: orderNumber,
        goodName: items[0]?.productName || '상품',
        buyerName: memberInfo?.name || '구매자',
        buyerEmail: memberInfo?.email || '',
        buyerPhone: memberInfo?.phone || '',
        totalAmount,
        pointAmount,
        shippingName,
        shippingPhone,
        shippingAddress,
        returnUrl: `${window.location.origin}/order-complete`,
      })

      console.log('결제 준비 완료:', preparedPayment)

      // 5. 포인트만으로 전액 결제인 경우 바로 승인 (별도 PG 요청 X)
      if (isPointPayment) {
        const approvalResult = await approvePayment({
          paymentId: preparedPayment.paymentId,
          paymentKey: preparedPayment.paymentKey,
          orderNumber: preparedPayment.orderNumber,
          paymentAmount: pointAmount,
          paymentMethod: 'POINT',
          pgCompany: 'POINT',
          totalAmount,
          pointAmount,
          shippingName,
          shippingPhone,
          shippingAddress,
          // ✅ 주문서 데이터 포함 (주문 생성에 필수)
          orderSheet: {
            items,
            totalAmount,
            pointAmount,
            paymentAmount: pointAmount, // 포인트 결제이므로 paymentAmount = pointAmount
            memberInfo,
            shippingInfo: {
              shippingName,
              shippingPhone,
              shippingAddress,
            },
          },
        })

        setPaymentStatus('completed')
        clearCheckout()
        // 장바구니 초기화 (장바구니에서 주문한 경우만)
        try {
          await clearCart()
        } catch (cartError) {
          console.warn('장바구니 초기화 실패:', cartError)
        }
        router.push(`/order-complete/${approvalResult.orderId}`)
        return
      }

      // 5. 카드 결제인 경우 결제 PG사 선택 및 결제 창 띄우기
      const pgCompany = preparedPayment.pgCompany // Backend에서 선택된 PG사

      console.log(`🟡 결제 PG사 선택됨: ${pgCompany}`)

      // 결제 데이터 저장 (모든 PG사 공통)
      const paymentDataForStorage = {
        paymentId: preparedPayment.paymentId,
        pgCompany: pgCompany, // PG사 정보 저장
        orderNumber: orderNumber,
        paymentAmount,
        totalAmount,
        pointAmount,
        shippingName,
        shippingPhone,
        shippingAddress,
        // 주문 정보도 함께 저장 (승인 API 호출 시 필요)
        orderSheet: {
          items,
          totalAmount,
          pointAmount,
          paymentAmount,
          memberInfo,
          shippingInfo: {
            shippingName,
            shippingPhone,
            shippingAddress,
          },
        },
      }
      sessionStorage.setItem('lastPaymentData', JSON.stringify(paymentDataForStorage))
      console.log(`🟡 결제 데이터 저장 완료 (PG사: ${pgCompany}):`, paymentDataForStorage)

      // 콜백 함수 실행
      await onPaymentReady({
        preparedPayment,
        paymentDataForStorage,
        orderNumber,
      })
    } catch (err) {
      const errorMessage = err instanceof Error ? err.message : '결제 처리 중 오류가 발생했습니다.'
      alert(errorMessage)
      console.error('결제 처리 오류:', err)
      setPaymentStatus('failed')
    } finally {
      setIsProcessing(false)
    }
  }

  // 공통 결제 버튼 클릭 핸들러
  const handleCheckout = async () => {
    await handlePaymentReady(async ({ preparedPayment, paymentDataForStorage, orderNumber }) => {
      const pgCompany = preparedPayment.pgCompany
      console.log('🟡 결제 준비 완료, PG사:', pgCompany)

      // Backend에서 선택된 PG사에 따라 분기
      if (pgCompany === 'INICIS') {
        console.log('🟡 INICIS 결제 처리')
        return handleIniciPayment(preparedPayment, paymentDataForStorage, orderNumber, items, memberInfo, paymentAmount)
      } else if (pgCompany === 'TOSS_PAY') {
        console.log('🟡 TOSS_PAY 결제 처리')
        return handleTossPaymentButtonClick(preparedPayment, paymentDataForStorage, orderNumber)
      } else if (pgCompany === 'POINT') {
        // POINT는 여기에서 처리하지 않음 (이미 handlePaymentReady에서 처리됨)
        console.log('🟡 POINT 결제 (이미 처리됨)')
        return
      } else {
        throw new Error(`지원하지 않는 PG사입니다: ${pgCompany}`)
      }
    })
  }

  /**
   * INICIS 결제 처리
   */
  const handleIniciPayment = async (
    preparedPayment: any,
    paymentDataForStorage: any,
    orderNumber: string,
    items: any[],
    memberInfo: any,
    paymentAmount: number
  ): Promise<void> => {
    return new Promise<void>((resolve, reject) => {
      try {
        // 이니시스 SDK 확인
        const INIStdPay = (window as any).INIStdPay
        if (!INIStdPay) {
          throw new Error('이니시스 결제 모듈이 로드되지 않았습니다.')
        }

        // 동적으로 Form 요소 생성
        const form = document.createElement('form')
        form.name = 'INIStdPayForm'
        form.method = 'POST'
        form.target = '_blank' // 새 창에서 결제 페이지 열기

        // 이니시스 필수 파라미터 추가
        const fields = {
          version: '1.0',
          mid: preparedPayment.mid,
          oid: orderNumber,
          price: String(paymentAmount),
          goodname: items[0]?.productName || '상품',
          buyername: memberInfo?.name || '구매자',
          buyertel: memberInfo?.phone || '',
          buyeremail: memberInfo?.email || '',
          returnUrl: `${window.location.origin}/api/payments/inicis-callback`, // 콜백 URL
          closeUrl: `${window.location.origin}/checkout`,
          signature: preparedPayment.signature,
          verification: preparedPayment.verification,
          mKey: preparedPayment.mKey,
          timestamp: String(preparedPayment.timestamp),
          acceptmethod: 'HPP(1):below1000',
          currency: 'WON',
          use_chkfake: 'Y',
          gopaymethod: '',
        }

        // Form에 hidden input 필드 추가
        Object.entries(fields).forEach(([key, value]) => {
          const input = document.createElement('input')
          input.type = 'hidden'
          input.name = key
          input.value = value as string
          form.appendChild(input)
        })

        // Form을 DOM에 추가
        document.body.appendChild(form)

        console.log('🟡 이니시스 Form 생성:', fields)
        console.log('🟡 INIStdPay.pay() 호출 시작')

        // 이니시스 SDK 호출
        INIStdPay.pay('INIStdPayForm')

        // SDK가 Form을 처리할 시간을 줌
        setTimeout(() => {
          try {
            const formElement = document.querySelector('form[name="INIStdPayForm"]')
            if (formElement && formElement.parentNode) {
              formElement.parentNode.removeChild(formElement)
            }
            console.log('🟡 이니시스 Form 정리 완료')
          } catch (cleanupErr) {
            console.warn('Form 정리 중 오류:', cleanupErr)
          }
        }, 1000)

        console.log('🟡 이니시스 결제 창 열림')
        resolve()
      } catch (err) {
        const errorMessage = err instanceof Error ? err.message : '이니시스 결제 창 호출 중 오류가 발생했습니다.'
        console.error('🔴 이니시스 결제 창 호출 오류:', err)
        setPaymentStatus('failed')
        setIsProcessing(false)
        alert(errorMessage)
        reject(err)
      }
    })
  }

  /**
   * 토스페이 결제 처리 (Toss Payments SDK v2 - loadTossPayments 방식)
   *
   * 공식 문서: https://docs.tosspayments.com/sdk/v2/js
   *
   * 최신 SDK 사용법:
   * 1. loadTossPayments() 함수로 SDK 로드
   * 2. payment() 메서드로 결제 객체 생성
   * 3. requestPayment() 메서드로 결제 요청
   */
  const handleTossPaymentButtonClick = async (
    preparedPayment: any,
    paymentDataForStorage: any,
    orderNumber: string
  ): Promise<void> => {
    try {
      console.log('🟡 토스페이 결제 시작')

      // ✅ 1. clientKey 확인
      const clientKey = preparedPayment.mid
      if (!clientKey) {
        throw new Error('토스페이 clientKey가 없습니다.')
      }

      console.log('🟡 clientKey:', clientKey)
      console.log('🟡 preparedPayment:', preparedPayment)

      // ✅ 2. TossPayments SDK 확인
      const TossPaymentsSDK = (window as any).TossPayments

      // 디버그: 전역 객체 확인
      console.log('🟡 window 객체 확인:')
      console.log('   - window.TossPayments:', TossPaymentsSDK ? '✅ 있음' : '❌ 없음')
      console.log('   - window.INIStdPay:', (window as any).INIStdPay ? '✅ 있음' : '❌ 없음')
      console.log('   - window 키들:', Object.keys(window).slice(0, 20))

      let finalTossPaymentsSDK = TossPaymentsSDK

      if (!finalTossPaymentsSDK) {
        // SDK가 없으면 로드 대기
        console.warn('⏳ TossPayments SDK 로드 중... 2초 대기')
        await new Promise(resolve => setTimeout(resolve, 2000))

        finalTossPaymentsSDK = (window as any).TossPayments
        if (!finalTossPaymentsSDK) {
          throw new Error(
            '토스페이 SDK를 로드할 수 없습니다.\n' +
            '- layout.tsx에서 SDK 스크립트가 로드되었는지 확인하세요.\n' +
            '- 브라우저 콘솔에서 네트워크 탭을 확인하세요.'
          )
        }
      }

      console.log('🟡 window.TossPayments 확인됨')

      // ✅ 3. tossPayments 인스턴스 생성
      const tossPayments = finalTossPaymentsSDK(clientKey)
      console.log('🟡 TossPayments 인스턴스 생성 완료')

      // ✅ 4. customerKey 생성 (회원 식별용)
      const customerKey = `CUSTOMER_${Date.now()}_${Math.random().toString(36).substring(7)}`
      console.log('🟡 customerKey:', customerKey)

      // ✅ 5. payment 객체 생성 (회원 결제)
      const payment = tossPayments.payment({
        customerKey,
      })
      console.log('🟡 payment 객체 생성 완료')

      // ✅ 6. 결제 요청 (SDK가 결제창을 띄움)
      console.log('🟡 결제 요청 시작 - orderId:', orderNumber)

      // 전화번호에서 특수문자 제거 (토스페이 요구사항)
      const cleanPhone = (phone: string) => {
        if (!phone) return ''
        return phone.replace(/[^0-9]/g, '') // 숫자만 남김
      }

      await payment.requestPayment({
        method: 'CARD', // 신용카드 결제
        amount: {
          currency: 'KRW',
          value: paymentDataForStorage.paymentAmount,
        },
        orderId: orderNumber,
        orderName: (paymentDataForStorage.orderSheet?.items?.[0]?.productName || '상품'),
        successUrl: `${window.location.origin}/order-complete/toss-success`,
        failUrl: `${window.location.origin}/checkout`,
        customerEmail: paymentDataForStorage.orderSheet?.memberInfo?.email || '',
        customerName: paymentDataForStorage.orderSheet?.memberInfo?.name || '구매자',
        customerMobilePhone: cleanPhone(paymentDataForStorage.orderSheet?.memberInfo?.phone || ''),
      })

      console.log('🟢 requestPayment 호출 완료')

    } catch (err) {
      const errorMessage = err instanceof Error ? err.message : '토스페이 결제 중 오류가 발생했습니다.'
      console.error('🔴 토스페이 결제 오류:', err)
      alert(errorMessage)
      setPaymentStatus('failed')
    } finally {
      setIsProcessing(false)
    }
  }


  // 로딩 상태
  if (isLoading && !isInitialized) {
    return (
      <main className="min-h-screen bg-gray-50 py-8">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="flex justify-center items-center py-24">
            <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-blue-500"></div>
            <span className="ml-3 text-gray-600">주문서를 불러오는 중...</span>
          </div>
        </div>
      </main>
    )
  }

  // 에러 상태
  if (error) {
    return (
      <main className="min-h-screen bg-gray-50 py-8">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="bg-red-50 border border-red-200 rounded-lg p-8 text-center">
            <h2 className="text-2xl font-bold text-red-800 mb-2">
              오류가 발생했습니다
            </h2>
            <p className="text-red-600 mb-6">{error}</p>
            <div className="flex gap-4 justify-center">
              <Link
                href="/"
                className="inline-block bg-gray-500 text-white px-6 py-2 rounded-lg hover:bg-gray-600 transition-colors"
              >
                상품 목록으로
              </Link>
              <Link
                href="/cart"
                className="inline-block bg-blue-500 text-white px-6 py-2 rounded-lg hover:bg-blue-600 transition-colors"
              >
                장바구니로
              </Link>
            </div>
          </div>
        </div>
      </main>
    )
  }

  // 주문 상품이 없음
  if (items.length === 0) {
    return (
      <main className="min-h-screen bg-gray-50 py-8">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="bg-white rounded-lg shadow p-12 text-center">
            <h2 className="text-2xl font-bold text-gray-900 mb-2">
              주문할 상품이 없습니다
            </h2>
            <p className="text-gray-600 mb-8">
              장바구니에서 상품을 선택하거나 상품을 구매하세요.
            </p>
            <Link
              href="/"
              className="inline-block bg-blue-600 text-white px-8 py-3 rounded-lg hover:bg-blue-700 transition-colors font-medium"
            >
              계속 쇼핑하기
            </Link>
          </div>
        </div>
      </main>
    )
  }

  // 주문서 페이지
  return (
    <main className="min-h-screen bg-white">
      {/* 상단 네비게이션 (회색 배경) */}
      <div className="bg-gray-100 border-b border-gray-300 px-4 sm:px-6 lg:px-8 py-3">
        <div className="max-w-7xl mx-auto">
          <Link href="/" className="text-blue-600 hover:text-blue-700 text-sm font-medium">
            ← 쇼핑계속하기
          </Link>
        </div>
      </div>

      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-8">
          {/* 좌측: 주문 정보 (약 2/3) */}
          <div className="lg:col-span-2 space-y-0">
            {/* 주문자 정보 */}
            <CheckoutMemberInfo />

            {/* 배송지 정보 */}
            <CheckoutShippingInfo />

            {/* 쿠폰/배송 정보 */}
            <div className="border-t border-gray-200 pt-6">
              <h3 className="text-lg font-bold text-gray-900 mb-4">쿠폰 · 배송</h3>
              <div className="bg-gray-50 p-4 rounded-lg">
                <p className="text-sm text-gray-600">
                  배송 정보는 배송지 입력 후 표시됩니다.
                </p>
              </div>
            </div>

            {/* 우송상품 */}
            <div className="border-t border-gray-200 pt-6">
              <h3 className="text-lg font-bold text-gray-900 mb-4">우송상품</h3>
              <OrderItemsList />
            </div>

            {/* 결제수단 */}
            <div className="border-t border-gray-200 pt-6">
              <PaymentMethodSelect />
            </div>
          </div>

          {/* 우측: 가격 요약 (고정, 약 1/3) */}
          <div className="lg:sticky lg:top-8 lg:h-fit">
            <OrderSummary />

            {/* 결제하기 버튼 */}
            <div className="mt-6 space-y-3">
              <button
                onClick={handleCheckout}
                disabled={totalAmount < 100 || isProcessing || !sdkReady}
                className={`w-full px-6 py-4 font-bold text-lg rounded-lg transition-colors ${
                  totalAmount < 100 || isProcessing || !sdkReady
                    ? 'bg-gray-300 text-gray-500 cursor-not-allowed'
                    : 'bg-blue-600 text-white hover:bg-blue-700'
                }`}
                title={!sdkReady ? '결제 SDK를 로드하는 중입니다...' : ''}
              >
                {!sdkReady
                  ? '결제 준비 중...'
                  : isProcessing
                    ? '결제 처리 중...'
                    : totalAmount < 100
                      ? '최소 결제액 미달'
                      : pointAmount === totalAmount
                        ? `${pointAmount.toLocaleString()}원 포인트로 결제하기`
                        : `${paymentAmount.toLocaleString()}원 결제하기`}
              </button>

              {/* 주의사항 */}
              <p className="text-xs text-gray-500 text-center">
                상품 배송 시작 후 취소는 불가능합니다.
              </p>
            </div>
          </div>
        </div>
      </div>
    </main>
  )
}
