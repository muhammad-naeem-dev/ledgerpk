import { api } from './client'
import type { HistoryPage, LoginResponse, Me, Recipient, SignupResponse, TransferResponse } from './types'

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

/** The registered user behind a phone number, so the sender can check the name before paying. */
export function findRecipient(phone: string) {
  return api<Recipient>(`/recipients?${new URLSearchParams({ phone })}`)
}

/** The same idempotency key must be sent again on a retry, so a retry never pays twice. */
export function sendMoney(idempotencyKey: string, body: { toPhone: string; amount: number }) {
  return api<TransferResponse>('/transfers', {
    method: 'POST',
    headers: { 'Idempotency-Key': idempotencyKey },
    body: JSON.stringify(body),
  })
}