const KEY = 'ledgerpk.session'

type Session = {
  token: string
  expiresAt: number
}

// sessionStorage keeps the token across a page refresh and forgets it when the tab closes.
// Any script on the page could read it, so the app must never render untrusted HTML.
// A production app would rather keep the token in an httpOnly cookie set by the server.

export function saveSession(token: string, expiresInSeconds: number) {
  const session: Session = { token, expiresAt: Date.now() + expiresInSeconds * 1000 }
  sessionStorage.setItem(KEY, JSON.stringify(session))
}

export function getToken(): string | null {
  const raw = sessionStorage.getItem(KEY)
  if (!raw) {
    return null
  }
  const session = JSON.parse(raw) as Session
  if (Date.now() >= session.expiresAt) {
    clearSession()
    return null
  }
  return session.token
}

export function clearSession() {
  sessionStorage.removeItem(KEY)
}