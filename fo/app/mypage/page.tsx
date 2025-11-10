'use client'

import { useEffect, useState, useRef } from 'react'
import { useRouter } from 'next/navigation'
import { getMember, logout } from '@/app/lib/api/auth'
import { useAuthStore } from '@/app/lib/store/authStore'
import { OrderResponse, getOrder } from '@/app/lib/api/order'
import MemberInfo from '@/app/components/mypage/MemberInfo'
import EditMemberForm from '@/app/components/mypage/EditMemberForm'
import OrderList, { type OrderListRef } from '@/app/components/mypage/OrderList'
import OrderItemCancelModal from '@/app/components/mypage/OrderItemCancelModal'
import PointsHistory from '@/app/components/mypage/PointsHistory'

export default function MyPage() {
  const router = useRouter()
  const member = useAuthStore((state) => state.member)
  const setMember = useAuthStore((state) => state.setMember)

  const [activeTab, setActiveTab] = useState<'member' | 'orders' | 'points'>('member')
  const [isEditing, setIsEditing] = useState(false)
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  // 부분취소 모달
  const [selectedOrder, setSelectedOrder] = useState<OrderResponse | null>(null)
  const [isCancelModalOpen, setIsCancelModalOpen] = useState(false)

  // ✅ OrderList 참조 (부분취소 후 새로고침용)
  const orderListRef = useRef<OrderListRef>(null)

  // 회원 정보 조회
  useEffect(() => {
    if (!member) {
      // 로그인하지 않은 경우 로그인 페이지로 이동
      router.push('/login')
      return
    }

    const fetchMember = async () => {
      try {
        setIsLoading(true)
        const response = await getMember()
        setMember(response)
      } catch (err) {
        setError(
          err instanceof Error ? err.message : '회원 정보를 조회할 수 없습니다.'
        )
      } finally {
        setIsLoading(false)
      }
    }

    fetchMember()
  }, [])

  const handleLogout = async () => {
    try {
      await logout()
      setMember(null)
      router.push('/')
    } catch (err) {
      setError(
        err instanceof Error ? err.message : '로그아웃 중 오류가 발생했습니다.'
      )
    }
  }

  const handleEditCancel = () => {
    setIsEditing(false)
  }

  const handleEditSuccess = () => {
    setIsEditing(false)
  }

  const handleCancelClick = async (order: OrderResponse) => {
    console.log('🔴 handleCancelClick called - orderId:', order.orderId)
    // ✅ 최신 주문 데이터 조회 (부분취소 반영 확인)
    try {
      const latestOrder = await getOrder(order.orderId)
      console.log('🔴 Latest order loaded - items:', latestOrder.items.map(i => ({id: i.productId, status: i.itemStatus})))
      setSelectedOrder(latestOrder)
    } catch (err) {
      console.error('Failed to load latest order:', err)
      setSelectedOrder(order) // Fallback to passed order
    }
    setIsCancelModalOpen(true)
  }

  const handleCancelSuccess = async () => {
    console.log('🔴 handleCancelSuccess called')
    // ✅ 주문 목록 새로고침 (부분취소 후 최신 데이터 로드)
    await orderListRef.current?.refetch()
    console.log('🔴 OrderList refetch completed')
    // 모달 닫기 및 선택된 주문 초기화
    setIsCancelModalOpen(false)
    setSelectedOrder(null)
  }

  if (isLoading) {
    return (
      <div className="min-h-screen flex items-center justify-center">
        <p className="text-gray-500">로딩 중...</p>
      </div>
    )
  }

  if (error) {
    return (
      <div className="min-h-screen flex items-center justify-center">
        <div className="rounded-md bg-red-50 p-4 text-red-700">
          {error}
        </div>
      </div>
    )
  }

  if (!member) {
    return null
  }

  return (
    <div className="min-h-screen bg-gray-50 py-12 px-4 sm:px-6 lg:px-8">
      <div className="mx-auto max-w-4xl">
        {/* 헤더 */}
        <div className="mb-8 flex items-center justify-between">
          <h1 className="text-3xl font-bold text-gray-900">마이페이지</h1>
          <button
            onClick={handleLogout}
            className="rounded-md bg-red-500 px-4 py-2 text-sm font-medium text-white hover:bg-red-600 transition-colors"
          >
            로그아웃
          </button>
        </div>

        {/* 탭 */}
        <div className="mb-6 border-b border-gray-200">
          <nav className="flex gap-8" aria-label="Tabs">
            <button
              onClick={() => {
                setActiveTab('member')
                setIsEditing(false)
              }}
              className={`pb-4 px-1 border-b-2 font-medium text-sm transition-colors ${
                activeTab === 'member'
                  ? 'border-blue-600 text-blue-600'
                  : 'border-transparent text-gray-600 hover:text-gray-900'
              }`}
            >
              회원 정보
            </button>
            <button
              onClick={() => setActiveTab('orders')}
              className={`pb-4 px-1 border-b-2 font-medium text-sm transition-colors ${
                activeTab === 'orders'
                  ? 'border-blue-600 text-blue-600'
                  : 'border-transparent text-gray-600 hover:text-gray-900'
              }`}
            >
              주문 관리
            </button>
            <button
              onClick={() => setActiveTab('points')}
              className={`pb-4 px-1 border-b-2 font-medium text-sm transition-colors ${
                activeTab === 'points'
                  ? 'border-blue-600 text-blue-600'
                  : 'border-transparent text-gray-600 hover:text-gray-900'
              }`}
            >
              적립금
            </button>
          </nav>
        </div>

        {/* 콘텐츠 */}
        <div className="rounded-lg bg-white shadow">
          <div className="p-8">
            {activeTab === 'member' ? (
              <>
                {isEditing ? (
                  <>
                    <h2 className="text-xl font-semibold text-gray-900 mb-6">
                      정보 수정
                    </h2>
                    <EditMemberForm
                      member={member}
                      onCancel={handleEditCancel}
                      onSuccess={handleEditSuccess}
                    />
                  </>
                ) : (
                  <MemberInfo
                    member={member}
                    onEdit={() => setIsEditing(true)}
                  />
                )}
              </>
            ) : activeTab === 'orders' ? (
              <>
                <h2 className="text-xl font-semibold text-gray-900 mb-6">
                  주문 목록
                </h2>
                <OrderList ref={orderListRef} onCancelClick={handleCancelClick} />
              </>
            ) : (
              <>
                <h2 className="text-xl font-semibold text-gray-900 mb-6">
                  적립금 현황
                </h2>
                <PointsHistory />
              </>
            )}
          </div>
        </div>
      </div>

      {/* 부분취소 모달 */}
      {selectedOrder && (
        <OrderItemCancelModal
          order={selectedOrder}
          isOpen={isCancelModalOpen}
          onClose={() => {
            setIsCancelModalOpen(false)
            setSelectedOrder(null)
          }}
          onSuccess={handleCancelSuccess}
        />
      )}
    </div>
  )
}
