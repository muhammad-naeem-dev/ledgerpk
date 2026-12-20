import { clearSession, getToken } from '../features/auth/session'

/** An error answer from the API, read from its RFC 9457 problem details. */
export class ApiError extends Error {
  readonly status: number
  readonly code: string

  constructor(status: number, code: string, message: string) {
    super(message)
    this.status = status
    this.code = code
  }
}

/** Calls /api/v1{path} with the session token and turns error answers into ApiError. */
export async function api<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers)
  headers.set('Accept', 'application/json')
  if (init.body !== undefined) {
    headers.set('Content-Type', 'application/json')
  }
  const token = getToken()
  if (token) {
    headers.set('Authorization', `Bearer ${token}`)
  }

  const response = await fetch(`/api/v1${path}`, { ...init, headers })

  if (response.status === 401 && token) {
    // The token expired or was rejected: forget it and start again at the login page.
    clearSession()
    window.location.assign('/login')
  }
  if (!response.ok) {
    throw await toApiError(response)
  }
  if (response.status === 204) {
    return undefined as T   // No Content: nothing to read
  }
  return (await response.json()) as T
}

async function toApiError(response: Response): Promise<ApiError> {
  const fallback = `HTTP_${response.status}`
  try {
    const problem = await response.json()
    return new ApiError(response.status, problem.code ?? fallback, problem.detail ?? problem.title ?? fallback)
  } catch {
    // Some answers, such as Spring Security's 401, have no body.
    return new ApiError(response.status, fallback, response.statusText || 'Request failed')
  }
}

const friendlyMessages: Record<string, string> = {
  INVALID_CREDENTIALS: 'Phone number or password is wrong.',
  PHONE_ALREADY_REGISTERED: 'This phone number already has an account. Log in instead.',
  USER_NOT_FOUND: 'No LedgerPK account uses this number.',
  CANNOT_SEND_TO_SELF: 'You cannot send money to yourself.',
  INSUFFICIENT_FUNDS: 'Your balance is too low for this amount.',
  ACCOUNT_FROZEN: 'This wallet is frozen, so money cannot move. Please contact support.',
  IDEMPOTENCY_KEY_REUSED: 'This payment was already sent with different details. Start again.',
  LOGIN_LOCKED: 'Too many wrong passwords. Please wait 15 minutes and try again.',
  RATE_LIMITED: 'Too many requests. Please wait a minute and try again.',
  INTERNAL_ERROR: 'Something went wrong on our side. Please try again.',
  OTP_INVALID: 'That code is wrong. Check the SMS and try again.',
  OTP_EXPIRED: 'This code has expired. Ask for a new one.',
  OTP_ATTEMPTS_EXCEEDED: 'Too many wrong codes. Ask for a new one.',
  OTP_START_AGAIN: 'This request has ended. Please go back and start again.',
  OTP_RESEND_TOO_SOON: 'Please wait a moment before asking for a new code.',
  OTP_LIMIT: 'Too many codes were sent to this number. Please try again in an hour.',
  WRONG_PASSWORD: 'Your current password is wrong.',
  DAILY_LIMIT_EXCEEDED: 'This would go over your daily limit of Rs 100,000. Try a smaller amount or wait until tomorrow.',
  TRANSFER_NOT_FOUND: 'This transfer was not found.',
  ALREADY_REVERSED: 'This transfer was already reversed.',
  NOT_REVERSIBLE: 'Only a transfer that moved money can be reversed.',
}

/** Text to show the user for any error thrown by api(). */
export function errorMessage(error: unknown): string {
  if (error instanceof ApiError) {
    return friendlyMessages[error.code] ?? error.message
  }
  return 'Could not reach LedgerPK. Is the backend running?'
}
