'use client'

import { useEffect } from 'react'
import { useRouter, usePathname } from 'next/navigation'
import { useAuthStore } from '@/app/lib/store/authStore'
import { useCartStore } from '@/app/lib/store/cartStore'
import { logout } from '@/app/lib/api/auth'
import Link from 'next/link'

export default function Header() {
  const router = useRouter()
  const pathname = usePathname()
  const member = useAuthStore((state) => state.member)
  const setMember = useAuthStore((state) => state.setMember)
  const itemCount = useCartStore((state) => state.itemCount)
  const fetchCart = useCartStore((state) => state.fetchCart)

  // 페이지 로드 시 장바구니 개수 조회
  useEffect(() => {
    fetchCart().catch((error) => {
      console.error('Failed to fetch cart:', error)
    })
  }, [fetchCart])

  // 주문서 페이지는 헤더 표시하지 않음 (추후 추가 예정)
  const isOrderPage = pathname.startsWith('/order')

  if (isOrderPage) {
    return null
  }

  const handleLogout = async () => {
    try {
      await logout()
      setMember(null)
      router.push('/')
    } catch (error) {
      console.error('로그아웃 실패:', error)
    }
  }

  return (
    <header className="border-b border-gray-200 bg-white">
      <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
        <div className="flex items-center justify-between h-16">
          {/* 로고 */}
          <Link href="/" className="flex items-center gap-2 font-bold text-xl text-gray-900">
            <div className="flex h-8 w-8 items-center justify-center rounded-full bg-blue-500 text-white text-sm">
              O
            </div>
            <span>오늘의집</span>
          </Link>

          {/* 우측 메뉴 */}
          <div className="flex items-center gap-6">
            {/* 장바구니 버튼 */}
            <Link
              href="/cart"
              className="relative text-gray-600 hover:text-gray-900 transition-colors"
              title="장바구니"
            >
              <svg
                className="w-6 h-6"
                fill="none"
                stroke="currentColor"
                viewBox="0 0 24 24"
              >
                <path
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  strokeWidth={2}
                  d="M16 11V7a4 4 0 00-8 0v4M5 9h14l1 12H4L5 9z"
                />
              </svg>
              {itemCount > 0 && (
                <span className="absolute -top-2 -right-2 inline-flex items-center justify-center px-2 py-1 text-xs font-bold leading-none text-white transform translate-x-1/2 -translate-y-1/2 bg-red-600 rounded-full">
                  {itemCount}
                </span>
              )}
            </Link>

            {member ? (
              <>
                <span className="text-sm text-gray-700">
                  {member.name}님
                </span>
                <Link
                  href="/mypage"
                  className="text-sm text-gray-600 hover:text-gray-900"
                >
                  마이페이지
                </Link>
                <button
                  onClick={handleLogout}
                  className="text-sm text-gray-600 hover:text-gray-900"
                >
                  로그아웃
                </button>
              </>
            ) : (
              <>
                <Link
                  href="/login"
                  className="text-sm text-gray-600 hover:text-gray-900"
                >
                  로그인
                </Link>
                <Link
                  href="/signup"
                  className="text-sm text-blue-600 hover:text-blue-700 font-medium"
                >
                  회원가입
                </Link>
              </>
            )}
          </div>
        </div>
      </div>
    </header>
  )
}
