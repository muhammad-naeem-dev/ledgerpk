import { EyeInvisibleOutlined, EyeOutlined } from '@ant-design/icons'
import { useState } from 'react'
import type { Me } from '../../api/types'
import { moneyParts } from '../../shared/formatMoney'
import { LedgerLines } from '../../shared/Logo'
import { formatPhone } from '../../shared/phone'

const HIDE_KEY = 'ledgerpk.hideBalance'

/** The balance, large, with a button to hide it from people nearby. The choice is remembered on this device. */
export function BalanceCard({ me }: { me: Me | undefined }) {
  const [hidden, setHidden] = useState(() => localStorage.getItem(HIDE_KEY) === '1')

  function toggle() {
    localStorage.setItem(HIDE_KEY, hidden ? '0' : '1')
    setHidden(!hidden)
  }

  const parts = me ? moneyParts(me.balance) : null

  return (
    <section className="balance-card" aria-label="Your balance">
      <LedgerLines className="balance-mark" />
      <div className="balance-top">
        <span className="balance-label">Available balance</span>
        <button type="button" className="balance-eye" onClick={toggle} aria-label={hidden ? 'Show balance' : 'Hide balance'}>
          {hidden ? <EyeInvisibleOutlined /> : <EyeOutlined />}
        </button>
      </div>
      <div className="balance-value amount">
        {!parts ? (
          <span className="skeleton" style={{ width: 180, height: 36, opacity: 0.3 }} />
        ) : hidden ? (
          <>
            <small>Rs </small>• • • • •
          </>
        ) : (
          <>
            <small>Rs </small>
            {parts.rupees}
            <small>.{parts.paisa}</small>
          </>
        )}
      </div>
      <div className="balance-foot">
        {me && formatPhone(me.phone)}
        {me?.frozen && <span className="frozen-pill">Frozen</span>}
      </div>
    </section>
  )
}
