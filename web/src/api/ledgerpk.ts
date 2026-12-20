import { api } from './client'
import type { HistoryPage, LoginResponse, Me, SignupResponse } from './types'

export function login(body: { phone: string; password: string }) {
  return api<LoginResponse>('/auth/login', { method: 'POST', body: JSON.stringify(body) })
}

export function signup(body: { phone: string; fullName: string; password: string }) {
  return api<SignupResponse>('/auth/signup', { method: 'POST', body: JSON.stringify(body) })
}

export function getMe() {
  return api<Me>('/me')
}

/** One page of the passbook, newest first. Pass the previous page's nextCursor to get the next one. */
export function getHistory(cursor?: number, limit = 20) {
  const params = new URLSearchParams({ limit: String(limit) })
  if (cursor !== undefined) {
    params.set('cursor', String(cursor))
  }
  return api<HistoryPage>(`/me/transactions?${params}`)
}