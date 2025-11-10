'use client'

import { useState } from 'react'
import { useRouter } from 'next/navigation'
import { login } from '@/app/lib/api/auth'
import { loginSchema, type LoginFormData } from '@/app/lib/validations/auth'
import { useAuthStore } from '@/app/lib/store/authStore'
import { cn } from '@/app/lib/utils'

export default function LoginForm() {
  const router = useRouter()
  const setMember = useAuthStore((state) => state.setMember)

  const [formData, setFormData] = useState<Partial<LoginFormData>>({
    email: '',
    password: '',
  })
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [isLoading, setIsLoading] = useState(false)
  const [submitError, setSubmitError] = useState('')

  const handleChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const { name, value } = e.currentTarget

    setFormData((prev) => ({
      ...prev,
      [name]: value,
    }))

    // 필드별 에러 제거
    if (errors[name]) {
      setErrors((prev) => {
        const newErrors = { ...prev }
        delete newErrors[name]
        return newErrors
      })
    }
  }

  const handleSubmit = async (e: React.FormEvent<HTMLFormElement>) => {
    e.preventDefault()
    setSubmitError('')
    setErrors({})

    try {
      // Zod 검증
      const validated = loginSchema.parse(formData)

      setIsLoading(true)

      // API 호출
      const response = await login(validated)

      // 로그인 상태 저장
      setMember(response)

      // 메인 페이지로 이동
      router.push('/')
    } catch (error) {
      if (error instanceof Error) {
        // Zod 검증 에러
        if (error.message.includes('ZodError') || 'issues' in error) {
          const zodError = error as any
          const newErrors: Record<string, string> = {}
          zodError.issues?.forEach((issue: any) => {
            newErrors[issue.path[0]] = issue.message
          })
          setErrors(newErrors)
        } else {
          // API 에러
          setSubmitError(error.message)
        }
      } else {
        setSubmitError('로그인 중 오류가 발생했습니다.')
      }
    } finally {
      setIsLoading(false)
    }
  }

  return (
    <form onSubmit={handleSubmit} className="w-full space-y-4">
      {submitError && (
        <div className="rounded-md bg-red-50 p-4 text-sm text-red-700">
          {submitError}
        </div>
      )}

      {/* 이메일 */}
      <div>
        <input
          type="email"
          name="email"
          value={formData.email}
          onChange={handleChange}
          placeholder="이메일"
          className={cn(
            'w-full rounded-md border border-gray-300 px-3 py-3 text-sm placeholder-gray-400',
            'focus:border-blue-500 focus:outline-none focus:ring-blue-500',
            errors.email && 'border-red-500'
          )}
        />
        {errors.email && (
          <p className="mt-1 text-sm text-red-500">{errors.email}</p>
        )}
      </div>

      {/* 비밀번호 */}
      <div>
        <input
          type="password"
          name="password"
          value={formData.password}
          onChange={handleChange}
          placeholder="비밀번호"
          className={cn(
            'w-full rounded-md border border-gray-300 px-3 py-3 text-sm placeholder-gray-400',
            'focus:border-blue-500 focus:outline-none focus:ring-blue-500',
            errors.password && 'border-red-500'
          )}
        />
        {errors.password && (
          <p className="mt-1 text-sm text-red-500">{errors.password}</p>
        )}
      </div>

      {/* 로그인 버튼 */}
      <button
        type="submit"
        disabled={isLoading}
        className={cn(
          'w-full rounded-md bg-blue-500 py-3 font-semibold text-white',
          'hover:bg-blue-600 disabled:bg-gray-400',
          'transition-colors duration-200'
        )}
      >
        {isLoading ? '로그인 중...' : '로그인'}
      </button>

      {/* 하단 링크 */}
      <div className="flex justify-center gap-4 text-sm text-gray-600">
        <a href="#" className="hover:text-blue-500 hover:underline">
          비밀번호 재설정
        </a>
        <span>|</span>
        <a href="/signup" className="hover:text-blue-500 hover:underline">
          회원가입
        </a>
      </div>
    </form>
  )
}
