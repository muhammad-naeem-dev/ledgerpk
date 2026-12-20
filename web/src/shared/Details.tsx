import type { ReactNode } from 'react'

/** A list of label and value pairs, as on a receipt. */
export function Details({ items }: { items: { label: string; value: ReactNode }[] }) {
  return (
    <dl className="details card">
      {items.map((item) => (
        <div className="detail" key={item.label}>
          <dt>{item.label}</dt>
          <dd>{item.value}</dd>
        </div>
      ))}
    </dl>
  )
}
