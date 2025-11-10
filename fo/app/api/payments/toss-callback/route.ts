/**
 * 토스페이 결제 결과 처리 API 라우트
 *
 * 공식 Toss Pay API 참고: https://docs-pay.toss.im/reference/normal/create
 *
 * 토스페이는 결제 완료 후 retUrl로 리다이렉트하며,
 * 쿼리 파라미터에 txId, orderNo, amount 등을 포함하여 전달합니다.
 *
 * 예: https://yourdomain.com/api/payments/toss-callback?txId=...&orderNo=...&amount=...
 */

import { NextRequest, NextResponse } from 'next/server'

export async function GET(request: NextRequest) {
  try {
    // 쿼리 파라미터 추출 (공식 API의 파라미터명)
    const txId = request.nextUrl.searchParams.get('txId') || ''
    const orderNo = request.nextUrl.searchParams.get('orderNo') || ''
    const amount = request.nextUrl.searchParams.get('amount') || ''
    const resultCode = request.nextUrl.searchParams.get('resultCode') || ''
    const resultMsg = request.nextUrl.searchParams.get('resultMsg') || ''

    console.log('🟡 토스페이 콜백 수신:', {
      txId: txId ? '***' : null,
      orderNo,
      amount,
      resultCode,
      resultMsg,
    })

    // 실패 또는 취소 처리 (resultCode != '0000')
    if (resultCode !== '0000') {
      console.log('🔴 토스페이 결제 실패:', { resultCode, resultMsg })
      return new NextResponse(
        `
          <!DOCTYPE html>
          <html>
            <head>
              <meta charset="UTF-8">
              <title>결제 실패</title>
            </head>
            <body>
              <p>결제가 실패했습니다.</p>
              <script>
                window.location.href = '/checkout?error=${encodeURIComponent(resultMsg || '결제 실패')}';
              </script>
            </body>
          </html>
        `,
        {
          status: 200,
          headers: { 'Content-Type': 'text/html; charset=utf-8' },
        }
      )
    }

    // 성공 처리 (resultCode === '0000' && txId && orderNo)
    if (resultCode === '0000' && txId && orderNo) {
      console.log('🟢 토스페이 결제 성공:', { txId, orderNo, amount })

      // 토스페이 응답 데이터를 쿼리 파라미터로 전달
      const params = new URLSearchParams()
      params.append('txId', txId)
      params.append('orderNo', orderNo)
      if (amount) params.append('amount', amount)

      const redirectUrl = `/order-complete/toss-pending?${params.toString()}`

      return new NextResponse(
        `
          <!DOCTYPE html>
          <html>
            <head>
              <meta charset="UTF-8">
              <title>결제 처리 중...</title>
            </head>
            <body>
              <p>결제를 처리하는 중입니다...</p>
              <script>
                // order-complete/toss-pending 페이지로 리다이렉트
                window.location.href = '${redirectUrl}';
              </script>
            </body>
          </html>
        `,
        {
          status: 200,
          headers: { 'Content-Type': 'text/html; charset=utf-8' },
        }
      )
    }

    // 파라미터 누락
    console.error('🔴 토스페이 콜백 파라미터 누락:', {
      resultCode,
      txId,
      orderNo,
    })

    return new NextResponse(
      `
        <!DOCTYPE html>
        <html>
          <head>
            <meta charset="UTF-8">
            <title>결제 처리 오류</title>
          </head>
          <body>
            <p>결제 처리 중 오류가 발생했습니다.</p>
            <script>
              window.location.href = '/checkout?error=결제처리오류';
            </script>
          </body>
        </html>
      `,
      {
        status: 200,
        headers: { 'Content-Type': 'text/html; charset=utf-8' },
      }
    )
  } catch (error) {
    console.error('🔴 토스페이 콜백 처리 오류:', error)

    return new NextResponse(
      `
        <!DOCTYPE html>
        <html>
          <head>
            <meta charset="UTF-8">
            <title>결제 처리 오류</title>
          </head>
          <body>
            <p>결제 처리 중 오류가 발생했습니다.</p>
            <script>
              window.location.href = '/checkout?error=${encodeURIComponent(error instanceof Error ? error.message : '알 수 없는 오류')}';
            </script>
          </body>
        </html>
      `,
      {
        status: 200,
        headers: { 'Content-Type': 'text/html; charset=utf-8' },
      }
    )
  }
}
