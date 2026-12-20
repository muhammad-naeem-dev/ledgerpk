import type { ReactNode } from 'react'
import { LogoMark } from '../../shared/Logo'

/** Full screen on a phone, a card in the middle on a wider screen. Used by login, signup and password reset. */
export function AuthCard({ title, children }: { title: string; children: ReactNode }) {
  return (
    <div className="auth">
      <div className="auth-box">
        <div className="auth-brand">
          <LogoMark size={36} />
          LedgerPK
        </div>
        <h1 className="auth-title">{title}</h1>
        {children}
      </div>
      <p className="auth-foot muted small center">A portfolio project with mock money. No real payments.</p>
    </div>
  )
}
