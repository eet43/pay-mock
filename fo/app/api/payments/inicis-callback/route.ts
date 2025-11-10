/**
 * 이니시스 인증 응답 처리 API 라우트
 * 이니시스는 사용자 인증 후 POST 요청으로 이 엔드포인트에 데이터를 전송합니다.
 * 이 라우트는 POST 데이터를 받아서 sessionStorage에 저장할 수 있도록 쿼리 파라미터로 변환하여 페이지로 리다이렉트합니다.
 */

import { NextRequest, NextResponse } from 'next/server'

// CORS 정책 처리 (Inicis POST 요청 수락)
export async function OPTIONS(request: NextRequest) {
  return new NextResponse(null, {
    status: 200,
    headers: {
      'Access-Control-Allow-Origin': '*',
      'Access-Control-Allow-Methods': 'POST, OPTIONS',
      'Access-Control-Allow-Headers': 'Content-Type',
    },
  })
}

export async function POST(request: NextRequest) {
  try {
    // POST 본문 파싱 (이니시스가 application/x-www-form-urlencoded로 전송)
    const contentType = request.headers.get('content-type') || ''

    if (!contentType.includes('application/x-www-form-urlencoded')) {
      console.warn('Invalid content-type:', contentType)
      // 그래도 body를 읽으려고 시도
    }

    const formData = await request.formData()
    const params = new URLSearchParams()

    // 이니시스 응답 필드 추출
    const resultCode = formData.get('resultCode') as string
    const authToken = formData.get('authToken') as string
    const authUrl = formData.get('authUrl') as string
    const oid = formData.get('oid') as string
    const resultMsg = formData.get('resultMsg') as string
    const error = formData.get('error') as string

    console.log('이니시스 콜백 수신:', {
      resultCode,
      authToken: authToken ? '***' : null,
      authUrl: authUrl ? '***' : null,
      oid,
      resultMsg,
      error,
    })

    // 모든 필드를 쿼리 파라미터로 추가
    if (resultCode) params.append('resultCode', resultCode)
    if (authToken) params.append('authToken', authToken)
    if (authUrl) params.append('authUrl', authUrl)
    if (oid) params.append('oid', oid)
    if (resultMsg) params.append('resultMsg', resultMsg)
    if (error) params.append('error', error)

    // 에러가 있으면 플래그 추가
    if (error === 'true') {
      params.append('error', 'true')
    }

    // order-complete 페이지로 리다이렉트 (쿼리 파라미터 포함)
    // ⚠️ 아직 주문이 생성되지 않았으므로 임시 경로 사용
    // order-complete 페이지에서 승인 API 호출 후 실제 orderId로 리다이렉트
    const redirectUrl = `/order-complete/pending?${params.toString()}`
    console.log('리다이렉트 URL:', redirectUrl)

    // HTML 페이지를 반환하여 자동 리다이렉트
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
              // 모든 POST 데이터를 sessionStorage에 저장 (JSON으로 안전하게 이스케이프)
              const data = {
                resultCode: ${JSON.stringify(resultCode)},
                authToken: ${JSON.stringify(authToken)},
                authUrl: ${JSON.stringify(authUrl)},
                oid: ${JSON.stringify(oid)},
                resultMsg: ${JSON.stringify(resultMsg)},
                error: ${JSON.stringify(error)},
              };
              sessionStorage.setItem('inicisResponse', JSON.stringify(data));

              // order-complete 페이지로 리다이렉트
              window.location.href = '${redirectUrl}';
            </script>
          </body>
        </html>
      `,
      {
        status: 200,
        headers: {
          'Content-Type': 'text/html; charset=utf-8',
          'Access-Control-Allow-Origin': '*',
          'Access-Control-Allow-Methods': 'POST, OPTIONS',
          'Access-Control-Allow-Headers': 'Content-Type',
        },
      }
    )
  } catch (error) {
    console.error('이니시스 콜백 처리 오류:', error)

    // 에러 발생 시에도 order-complete 페이지로 리다이렉트 (에러 표시)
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
              window.location.href = '/order-complete/1?error=true&resultMsg=${encodeURIComponent(error instanceof Error ? error.message : '알 수 없는 오류')}';
            </script>
          </body>
        </html>
      `,
      {
        status: 200,
        headers: {
          'Content-Type': 'text/html; charset=utf-8',
          'Access-Control-Allow-Origin': '*',
          'Access-Control-Allow-Methods': 'POST, OPTIONS',
          'Access-Control-Allow-Headers': 'Content-Type',
        },
      }
    )
  }
}
