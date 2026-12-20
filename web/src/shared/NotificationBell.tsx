import { BellOutlined } from '@ant-design/icons'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { Badge, Button, Empty, Flex, Popover, Typography } from 'antd'
import { useEffect, useState } from 'react'
import { getNotifications } from '../api/ledgerpk'
import { formatDateTime } from './formatMoney'

// Which notifications are "new" is remembered in this browser only.
// A server-side read flag would follow the user across devices; that can come later.
function seenAtKey(userId: string) {
  return `ledgerpk.notificationsSeenAt.${userId}`
}

function readSeenAt(userId: string): number {
  return Number(localStorage.getItem(seenAtKey(userId)) ?? 0)
}

/** A bell in the top bar. Checks every 30 seconds; the number shows notifications not opened yet. */
export function NotificationBell({ userId }: { userId: string }) {
  const queryClient = useQueryClient()
  const [seenAt, setSeenAt] = useState(() => readSeenAt(userId))
  const notifications = useQuery({
    queryKey: ['notifications'],
    queryFn: getNotifications,
    refetchInterval: 30_000,
  })

  const items = notifications.data ?? []
  const unread = items.filter((item) => Date.parse(item.createdAt) > seenAt).length
  const newestId = items[0]?.id

  // A new notification usually means money arrived, so refresh the balance and the passbook too.
  useEffect(() => {
    if (newestId) {
      queryClient.invalidateQueries({ queryKey: ['me'] })
      queryClient.invalidateQueries({ queryKey: ['history'] })
    }
  }, [newestId, queryClient])

  function markAllSeen() {
    const now = Date.now()
    localStorage.setItem(seenAtKey(userId), String(now))
    setSeenAt(now)
  }

  const list =
    items.length === 0 ? (
      <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="No notifications yet" />
    ) : (
      <Flex vertical gap={12} style={{ width: 300, maxHeight: 360, overflowY: 'auto' }}>
        {items.map((item) => (
          <Flex key={item.id} vertical>
            <Typography.Text strong={Date.parse(item.createdAt) > seenAt}>{item.message}</Typography.Text>
            <Typography.Text type="secondary" style={{ fontSize: 12 }}>
              {formatDateTime(item.createdAt)}
            </Typography.Text>
          </Flex>
        ))}
      </Flex>
    )

  return (
    <Popover
      trigger="click"
      placement="bottomRight"
      title="Notifications"
      content={list}
      onOpenChange={(open) => {
        if (!open) {
          markAllSeen()   // new ones stay bold while the list is open, then count as seen
        }
      }}
    >
      <Badge count={unread} size="small">
        <Button type="text" icon={<BellOutlined />} aria-label="Notifications" />
      </Badge>
    </Popover>
  )
}
