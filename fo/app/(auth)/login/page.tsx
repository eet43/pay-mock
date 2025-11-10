'use client'

import { useEffect } from 'react'
import { useRouter } from 'next/navigation'
import LoginForm from '@/app/components/auth/LoginForm'
import { useAuthStore } from '@/app/lib/store/authStore'

export default function LoginPage() {
  const router = useRouter()
  const member = useAuthStore((state) => state.member)

  // 이미 로그인한 경우 메인 페이지로 이동
  useEffect(() => {
    if (member) {
      router.push('/')
    }
  }, [member, router])

  return (
    <div className="min-h-screen flex flex-col items-center justify-center bg-gray-50 px-4 sm:px-6 lg:px-8">
      <div className="w-full max-w-md space-y-8">
        {/* 로고 */}
        <div className="text-center">
          <div className="flex justify-center mb-4">
            <div className="flex h-12 w-12 items-center justify-center rounded-full bg-blue-500 text-white text-xl font-bold">
              O
            </div>
          </div>
          <h1 className="text-2xl font-bold text-gray-900">오늘의집</h1>
        </div>

        {/* 로그인 폼 */}
        <LoginForm />

        {/* SNS 로그인 */}
        <div className="space-y-4">
          <div className="relative">
            <div className="absolute inset-0 flex items-center">
              <div className="w-full border-t border-gray-300"></div>
            </div>
            <div className="relative flex justify-center text-sm">
              <span className="bg-gray-50 px-2 text-gray-500">
                SNS정보로 간단 로그인/회원가입
              </span>
            </div>
          </div>

          <div className="flex justify-center gap-6">
            <button className="flex h-12 w-12 items-center justify-center rounded-full bg-blue-600 text-white hover:bg-blue-700 transition-colors">
              <span className="text-xl">f</span>
            </button>
            <button className="flex h-12 w-12 items-center justify-center rounded-full bg-yellow-400 text-gray-800 hover:bg-yellow-500 transition-colors font-bold">
              K
            </button>
            <button className="flex h-12 w-12 items-center justify-center rounded-full bg-green-500 text-white hover:bg-green-600 transition-colors">
              N
            </button>
          </div>
        </div>

        {/* 추가 링크 */}
        <div className="space-y-3 border-t border-gray-200 pt-4">
          <a
            href="#"
            className="block text-center text-sm text-gray-500 hover:text-gray-700"
          >
            로그인에 문제가 있으신가요?
          </a>
          <button
            className="w-full rounded-md border border-gray-300 py-2 text-center text-sm font-medium text-gray-700 hover:bg-gray-50 transition-colors"
          >
            비회원 주문 조회하기
          </button>
        </div>
      </div>
    </div>
  )
}
