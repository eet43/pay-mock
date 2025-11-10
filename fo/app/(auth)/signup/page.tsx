'use client'

import { useEffect } from 'react'
import { useRouter } from 'next/navigation'
import SignupForm from '@/app/components/auth/SignupForm'
import { useAuthStore } from '@/app/lib/store/authStore'

export default function SignupPage() {
  const router = useRouter()
  const member = useAuthStore((state) => state.member)

  // 이미 로그인한 경우 메인 페이지로 이동
  useEffect(() => {
    if (member) {
      router.push('/')
    }
  }, [member, router])

  return (
    <div className="min-h-screen flex items-center justify-center bg-gray-50 px-4 sm:px-6 lg:px-8">
      <div className="w-full max-w-md space-y-8">
        {/* 헤더 */}
        <div className="text-center">
          <h1 className="text-3xl font-bold text-gray-900">회원가입</h1>
          <p className="mt-2 text-sm text-gray-600">
            SNS정보로 간단하게 가입하기
          </p>
        </div>

        {/* SNS 로그인 버튼 */}
        <div className="flex justify-center gap-4">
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

        {/* 구분선 */}
        <div className="relative">
          <div className="absolute inset-0 flex items-center">
            <div className="w-full border-t border-gray-300"></div>
          </div>
        </div>

        {/* 회원가입 폼 */}
        <SignupForm />
      </div>
    </div>
  )
}
