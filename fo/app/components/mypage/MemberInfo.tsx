'use client'

import { useEffect, useState } from 'react'
import type { Member } from '@/app/lib/api/auth'
import { cn } from '@/app/lib/utils'

interface MemberInfoProps {
  member: Member | null
  onEdit?: () => void
}

export default function MemberInfo({ member, onEdit }: MemberInfoProps) {
  if (!member) {
    return null
  }

  // 적립금 포맷
  const formatPoints = (points: number) => {
    return points.toLocaleString('ko-KR')
  }

  return (
    <div className="space-y-6">
      {/* 기본 정보 */}
      <div className="rounded-lg border border-gray-200 bg-white p-6">
        <h3 className="text-lg font-semibold text-gray-900 mb-4">기본 정보</h3>
        <div className="space-y-4">
          <div className="grid grid-cols-2 gap-4">
            <div>
              <p className="text-sm text-gray-600">이메일</p>
              <p className="mt-1 font-medium text-gray-900">{member.email}</p>
            </div>
            <div>
              <p className="text-sm text-gray-600">닉네임</p>
              <p className="mt-1 font-medium text-gray-900">{member.name}</p>
            </div>
          </div>
          {member.phone && (
            <div>
              <p className="text-sm text-gray-600">전화번호</p>
              <p className="mt-1 font-medium text-gray-900">{member.phone}</p>
            </div>
          )}
          {member.address && (
            <div>
              <p className="text-sm text-gray-600">주소</p>
              <p className="mt-1 font-medium text-gray-900">{member.address}</p>
            </div>
          )}
        </div>
      </div>

      {/* 적립금 정보 */}
      <div className="rounded-lg border border-gray-200 bg-blue-50 p-6">
        <h3 className="text-lg font-semibold text-gray-900 mb-4">적립금</h3>
        <div className="text-center">
          <p className="text-sm text-gray-600">보유 적립금</p>
          <p className="mt-2 text-4xl font-bold text-blue-600">
            {formatPoints(member.pointBalance ?? 0)}
          </p>
          <p className="mt-1 text-sm text-gray-500">원</p>
        </div>
      </div>

      {/* 수정 버튼 */}
      {onEdit && (
        <button
          onClick={onEdit}
          className={cn(
            'w-full rounded-md bg-blue-500 py-2 font-semibold text-white',
            'hover:bg-blue-600 transition-colors'
          )}
        >
          정보 수정
        </button>
      )}
    </div>
  )
}
