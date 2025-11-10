'use client'

import { useState } from 'react'
import { updateMember } from '@/app/lib/api/auth'
import { memberUpdateSchema, type MemberUpdateFormData } from '@/app/lib/validations/auth'
import { useAuthStore } from '@/app/lib/store/authStore'
import type { Member } from '@/app/lib/api/auth'
import { cn } from '@/app/lib/utils'

interface EditMemberFormProps {
  member: Member
  onCancel?: () => void
  onSuccess?: () => void
}

export default function EditMemberForm({
  member,
  onCancel,
  onSuccess,
}: EditMemberFormProps) {
  const setMember = useAuthStore((state) => state.setMember)

  const [formData, setFormData] = useState<Partial<MemberUpdateFormData>>({
    name: member.name,
    phone: member.phone,
    address: member.address,
  })
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [isLoading, setIsLoading] = useState(false)
  const [submitError, setSubmitError] = useState('')

  const handleChange = (
    e: React.ChangeEvent<HTMLInputElement | HTMLTextAreaElement>
  ) => {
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
      const validated = memberUpdateSchema.parse(formData)

      setIsLoading(true)

      // API 호출
      const response = await updateMember({
        name: validated.name,
        phone: validated.phone,
        address: validated.address || '',
      })

      // 로그인 상태 업데이트
      setMember(response)

      onSuccess?.()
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
        setSubmitError('정보 수정 중 오류가 발생했습니다.')
      }
    } finally {
      setIsLoading(false)
    }
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-4">
      {submitError && (
        <div className="rounded-md bg-red-50 p-4 text-sm text-red-700">
          {submitError}
        </div>
      )}

      {/* 이메일 (읽기 전용) */}
      <div>
        <label htmlFor="email" className="block text-sm font-medium text-gray-700">
          이메일 (수정 불가)
        </label>
        <input
          type="email"
          id="email"
          value={member.email}
          disabled
          className="mt-1 block w-full rounded-md border border-gray-300 bg-gray-100 px-3 py-2 text-sm text-gray-500"
        />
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
          className={cn(
            'mt-1 block w-full rounded-md border border-gray-300 px-3 py-2 text-sm',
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
            'mt-1 block w-full rounded-md border border-gray-300 px-3 py-2 text-sm',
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
          rows={3}
          className={cn(
            'mt-1 block w-full rounded-md border border-gray-300 px-3 py-2 text-sm',
            'focus:border-blue-500 focus:outline-none focus:ring-blue-500'
          )}
        />
      </div>

      {/* 버튼 */}
      <div className="flex gap-3">
        <button
          type="submit"
          disabled={isLoading}
          className={cn(
            'flex-1 rounded-md bg-blue-500 py-2 font-semibold text-white',
            'hover:bg-blue-600 disabled:bg-gray-400',
            'transition-colors duration-200'
          )}
        >
          {isLoading ? '수정 중...' : '저장'}
        </button>
        <button
          type="button"
          onClick={onCancel}
          className={cn(
            'flex-1 rounded-md border border-gray-300 bg-white py-2 font-semibold text-gray-700',
            'hover:bg-gray-50 transition-colors'
          )}
        >
          취소
        </button>
      </div>
    </form>
  )
}
