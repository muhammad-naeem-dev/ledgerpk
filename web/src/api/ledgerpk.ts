import { api } from './client'
import type {
  AdminUsersPage,
  HistoryPage,
  LoginResponse,
  Me,
  NotificationItem,
  Recipient,
  ReconciliationReport,
  SignupResponse,
  TopUpResponse,
  TransferResponse,
  WalletStatusResponse,
} from './types'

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

/** The 20 newest notifications of the logged-in user. */
export function getNotifications() {
  return api<NotificationItem[]>('/me/notifications')
}

// Admin only. The API answers 403 to anyone else.

export function adminListUsers(query: string, page: number, size = 20) {
  const params = new URLSearchParams({ query, page: String(page), size: String(size) })
  return api<AdminUsersPage>(`/admin/users?${params}`)
}

export function adminTopUp(idempotencyKey: string, body: { phone: string; amount: number }) {
  return api<TopUpResponse>('/admin/topups', {
    method: 'POST',
    headers: { 'Idempotency-Key': idempotencyKey },
    body: JSON.stringify(body),
  })
}

export function adminSetWalletStatus(action: 'freeze' | 'unfreeze', body: { phone: string; reason: string }) {
  return api<WalletStatusResponse>(`/admin/wallets/${action}`, { method: 'POST', body: JSON.stringify(body) })
}

export function runReconciliation() {
  return api<ReconciliationReport>('/admin/reconciliation')
}
