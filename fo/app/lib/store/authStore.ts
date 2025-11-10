'use client'

import { create } from 'zustand'
import type { Member } from '@/app/lib/api/auth'

/**
 * 인증 상태 타입
 */
interface AuthState {
  member: Member | null
  isLoading: boolean
  error: string | null
  setMember: (member: Member | null) => void
  setLoading: (loading: boolean) => void
  setError: (error: string | null) => void
  clearAuth: () => void
}

/**
 * 인증 상태 관리 Store (Zustand)
 */
export const useAuthStore = create<AuthState>((set) => ({
  member: null,
  isLoading: false,
  error: null,

  setMember: (member: Member | null) => set({ member }),
  setLoading: (loading: boolean) => set({ isLoading: loading }),
  setError: (error: string | null) => set({ error }),
  clearAuth: () => set({ member: null, error: null, isLoading: false }),
}))
