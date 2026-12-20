import { theme } from 'antd'
import { formatMoney } from './formatMoney'

/** Money in is green with a plus sign; money out uses the normal text colour. Red is kept for errors. */
export function Amount({ type, paisa }: { type: 'IN' | 'OUT'; paisa: number }) {
  const { token } = theme.useToken()
  return (
    <span className="amount" style={{ color: type === 'IN' ? token.colorSuccess : undefined }}>
      {type === 'IN' ? '+' : '\u2212'}
      {formatMoney(paisa)}
    </span>
  )
}