import { BellOutlined } from '@ant-design/icons'
import { useQuery } from '@tanstack/react-query'
import { useEffect, useState } from 'react'
import { getMe } from '../../api/ledgerpk'
import { formatDateTime } from '../../shared/formatMoney'
import { useNotifications } from '../../shared/notifications'
import { PageHeader } from '../../shared/PageHeader'

export function NotificationsPage() {
  const me = useQuery({ queryKey: ['me'], queryFn: getMe })
  return (
    <>
      <PageHeader title="Notifications" back="/" />
      {me.data && <NotificationList userId={me.data.userId} />}
    </>
  )
}

function NotificationList({ userId }: { userId: string }) {
  const { query, items, seenAt, markAllSeen } = useNotifications(userId)
  const [newerThan] = useState(seenAt)   // what was new when the page opened stays marked while it is open
  useEffect(() => markAllSeen, [markAllSeen])   // leaving the page counts everything as seen

  if (query.isPending) {
    return <div className="card empty">Loading…</div>
  }
  if (items.length === 0) {
    return <div className="card empty">No notifications yet.</div>
  }
  return (
    <div className="card list">
      {items.map((item) => {
        const isNew = Date.parse(item.createdAt) > newerThan
        return (
          <div className="row" key={item.id} style={{ cursor: 'default' }}>
            <span className="row-icon">
              <BellOutlined />
            </span>
            <span className="row-main">
              <span style={{ fontWeight: isNew ? 650 : 400 }}>{item.message}</span>
              <span className="row-sub">{formatDateTime(item.createdAt)}</span>
            </span>
            {isNew && <span aria-label="New" style={{ width: 8, height: 8, borderRadius: 4, background: 'var(--brand)' }} />}
          </div>
        )
      })}
    </div>
  )
}
