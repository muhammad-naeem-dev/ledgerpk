import { Typography } from 'antd'
import { useState } from 'react'
import type { HistoryItem } from '../../api/types'
import { Amount } from '../../shared/Amount'
import { Details } from '../../shared/Details'
import { dayLabel, formatDateTime, formatTime } from '../../shared/formatMoney'
import { PersonAvatar } from '../../shared/PersonAvatar'
import { formatPhone } from '../../shared/phone'
import { Sheet } from '../../shared/Sheet'

/** "Sent" or "Received" for a transfer; otherwise what the ledger calls it, such as "Top-up" or "Reversal". */
function kindOf(item: HistoryItem): string {
  if (item.description === 'Transfer') {
    return item.type === 'OUT' ? 'Sent' : 'Received'
  }
  return item.description
}

function groupByDay(items: HistoryItem[]): { label: string; items: HistoryItem[] }[] {
  const groups: { label: string; items: HistoryItem[] }[] = []
  for (const item of items) {
    const label = dayLabel(item.createdAt)
    if (groups.at(-1)?.label === label) {
      groups.at(-1)!.items.push(item)
    } else {
      groups.push({ label, items: [item] })
    }
  }
  return groups
}

type ActivityListProps = { items: HistoryItem[]; loading?: boolean; emptyText: string }

/** Passbook lines grouped by day. Tapping a line opens its details. */
export function ActivityList({ items, loading = false, emptyText }: ActivityListProps) {
  const [open, setOpen] = useState<HistoryItem | null>(null)

  if (loading) {
    return (
      <div className="card" aria-busy="true">
        {[0, 1, 2].map((index) => (
          <div className="row" key={index} style={{ cursor: 'default' }}>
            <span className="skeleton" style={{ width: 40, height: 40, borderRadius: '50%' }} />
            <span className="row-main" style={{ gap: 6 }}>
              <span className="skeleton" style={{ width: '55%', height: 14 }} />
              <span className="skeleton" style={{ width: '30%', height: 12 }} />
            </span>
          </div>
        ))}
      </div>
    )
  }

  if (items.length === 0) {
    return <div className="card empty">{emptyText}</div>
  }

  return (
    <div className="card">
      {groupByDay(items).map((group) => (
        <div className="day-group" key={group.label} role="group" aria-label={group.label}>
          <div className="day-label">{group.label}</div>
          {group.items.map((item) => (
            <button type="button" className="row" key={item.entryId} onClick={() => setOpen(item)}>
              <PersonAvatar name={item.counterpartyName} system={item.counterpartyPhone === null} />
              <span className="row-main">
                <span className="row-title">{item.counterpartyName}</span>
                <span className="row-sub">
                  {kindOf(item)} · {formatTime(item.createdAt)}
                </span>
              </span>
              <Amount type={item.type} paisa={item.amount} />
            </button>
          ))}
        </div>
      ))}
      {open && <ActivityDetails item={open} onClose={() => setOpen(null)} />}
    </div>
  )
}

function ActivityDetails({ item, onClose }: { item: HistoryItem; onClose: () => void }) {
  return (
    <Sheet title="Transaction details" onClose={onClose}>
      <div className="center" style={{ fontSize: 28, fontWeight: 700, margin: '8px 0 4px' }}>
        <Amount type={item.type} paisa={item.amount} />
      </div>
      <div className="center muted">{kindOf(item)}</div>
      <Details
        items={[
          { label: item.type === 'IN' ? 'From' : 'To', value: item.counterpartyName },
          ...(item.counterpartyPhone ? [{ label: 'Mobile number', value: formatPhone(item.counterpartyPhone) }] : []),
          { label: 'Date and time', value: formatDateTime(item.createdAt) },
          {
            label: 'Transaction ID',
            value: (
              <Typography.Text copyable={{ text: item.transactionId }} style={{ fontWeight: 550 }}>
                {item.transactionId.slice(0, 8)}…
              </Typography.Text>
            ),
          },
        ]}
      />
    </Sheet>
  )
}
