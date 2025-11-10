'use client'

import { useState } from 'react'
import { useRouter } from 'next/navigation'
import { signup } from '@/app/lib/api/auth'
import { signupSchema, type SignupFormData } from '@/app/lib/validations/auth'
import { cn } from '@/app/lib/utils'

export default function SignupForm() {
  const router = useRouter()
  const [formData, setFormData] = useState<Partial<SignupFormData>>({
    email: '',
    password: '',
    passwordConfirm: '',
    name: '',
    phone: '',
    address: '',
    agreeTerms: false,
  })
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [isLoading, setIsLoading] = useState(false)
  const [submitError, setSubmitError] = useState('')

  const handleChange = (
    e: React.ChangeEvent<HTMLInputElement | HTMLTextAreaElement>
  ) => {
    const { name, value, type } = e.currentTarget

    if (type === 'checkbox') {
      const checked = (e.currentTarget as HTMLInputElement).checked
      setFormData((prev) => ({
        ...prev,
        [name]: checked,
      }))
    } else {
      setFormData((prev) => ({
        ...prev,
        [name]: value,
      }))
    }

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
      const validated = signupSchema.parse(formData)

      setIsLoading(true)

      // API 호출
      const response = await signup({
        email: validated.email,
        password: validated.password,
        name: validated.name,
        phone: validated.phone,
        address: validated.address || '',
      })

      // 성공 시 로그인 페이지로 이동
      router.push('/login')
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
        setSubmitError('회원가입 중 오류가 발생했습니다.')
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
        <label htmlFor="email" className="block text-sm font-medium text-gray-700">
          이메일
        </label>
        <input
          type="email"
          id="email"
          name="email"
          value={formData.email}
          onChange={handleChange}
          placeholder="이메일"
          className={cn(
            'mt-1 block w-full rounded-md border border-gray-300 px-3 py-2 text-sm placeholder-gray-400',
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
        <label htmlFor="password" className="block text-sm font-medium text-gray-700">
          비밀번호
        </label>
        <input
          type="password"
          id="password"
          name="password"
          value={formData.password}
          onChange={handleChange}
          placeholder="비밀번호"
          className={cn(
            'mt-1 block w-full rounded-md border border-gray-300 px-3 py-2 text-sm placeholder-gray-400',
            'focus:border-blue-500 focus:outline-none focus:ring-blue-500',
            errors.password && 'border-red-500'
          )}
        />
        {errors.password && (
          <p className="mt-1 text-sm text-red-500">{errors.password}</p>
        )}
        <p className="mt-1 text-xs text-gray-500">
          8자 이상, 영문/숫자/특수문자(!@#$%^&*) 포함 필수
        </p>
      </div>

      {/* 비밀번호 재입력 */}
      <div>
        <label htmlFor="passwordConfirm" className="block text-sm font-medium text-gray-700">
          비밀번호 재입력
        </label>
        <input
          type="password"
          id="passwordConfirm"
          name="passwordConfirm"
          value={formData.passwordConfirm}
          onChange={handleChange}
          placeholder="비밀번호 재입력"
          className={cn(
            'mt-1 block w-full rounded-md border border-gray-300 px-3 py-2 text-sm placeholder-gray-400',
            'focus:border-blue-500 focus:outline-none focus:ring-blue-500',
            errors.passwordConfirm && 'border-red-500'
          )}
        />
        {errors.passwordConfirm && (
          <p className="mt-1 text-sm text-red-500">{errors.passwordConfirm}</p>
        )}
      </div>

      {/* 닉네임 */}
      <div>
        <label htmlFor="name" className="block text-sm font-medium text-gray-700">
          닉네임
        </label>
        <input
          type="text"
          id="name"
          name="name"
          value={formData.name}
          onChange={handleChange}
          placeholder="닉네임 (2-20자)"
          className={cn(
            'mt-1 block w-full rounded-md border border-gray-300 px-3 py-2 text-sm placeholder-gray-400',
            'focus:border-blue-500 focus:outline-none focus:ring-blue-500',
            errors.name && 'border-red-500'
          )}
        />
        {errors.name && (
          <p className="mt-1 text-sm text-red-500">{errors.name}</p>
        )}
      </div>

      {/* 전화번호 */}
      <div>
        <label htmlFor="phone" className="block text-sm font-medium text-gray-700">
          전화번호
        </label>
        <input
          type="tel"
          id="phone"
          name="phone"
          value={formData.phone}
          onChange={handleChange}
          placeholder="010-XXXX-XXXX"
          className={cn(
            'mt-1 block w-full rounded-md border border-gray-300 px-3 py-2 text-sm placeholder-gray-400',
            'focus:border-blue-500 focus:outline-none focus:ring-blue-500',
            errors.phone && 'border-red-500'
          )}
        />
        {errors.phone && (
          <p className="mt-1 text-sm text-red-500">{errors.phone}</p>
        )}
      </div>

      {/* 주소 */}
      <div>
        <label htmlFor="address" className="block text-sm font-medium text-gray-700">
          주소 (선택사항)
        </label>
        <textarea
          id="address"
          name="address"
          value={formData.address}
          onChange={handleChange}
          placeholder="주소"
          rows={2}
          className={cn(
            'mt-1 block w-full rounded-md border border-gray-300 px-3 py-2 text-sm placeholder-gray-400',
            'focus:border-blue-500 focus:outline-none focus:ring-blue-500'
          )}
        />
      </div>

      {/* 약관동의 */}
      <div>
        <label className="flex items-center">
          <input
            type="checkbox"
            name="agreeTerms"
            checked={formData.agreeTerms || false}
            onChange={handleChange}
            className="h-4 w-4 rounded border-gray-300 text-blue-600"
          />
          <span className="ml-2 text-sm text-gray-700">
            이용약관 및 개인정보 수집에 동의합니다.
          </span>
        </label>
        {errors.agreeTerms && (
          <p className="mt-1 text-sm text-red-500">{errors.agreeTerms}</p>
        )}
      </div>

      {/* 제출 버튼 */}
      <button
        type="submit"
        disabled={isLoading}
        className={cn(
          'w-full rounded-md bg-blue-500 py-2 font-semibold text-white',
          'hover:bg-blue-600 disabled:bg-gray-400',
          'transition-colors duration-200'
        )}
      >
        {isLoading ? '가입 중...' : '회원가입하기'}
      </button>

      {/* 로그인 링크 */}
      <p className="text-center text-sm text-gray-600">
        이미 이메일이 있으신가요?{' '}
        <a href="/login" className="font-medium text-blue-500 hover:underline">
          로그인
        </a>
      </p>
    </form>
  )
}
