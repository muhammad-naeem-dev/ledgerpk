import { BellOutlined } from '@ant-design/icons'
import { Badge } from 'antd'
import { Link } from 'react-router'
import { useNotifications } from './notifications'

/** The bell on the home screen. The number shows notifications not opened yet. */
export function NotificationBell({ userId }: { userId: string }) {
  const { unread } = useNotifications(userId)
  return (
    <Link to="/notifications" className="icon-link" aria-label={unread ? `Notifications, ${unread} new` : 'Notifications'}>
      <Badge count={unread} size="small">
        <BellOutlined style={{ fontSize: 21 }} />
      </Badge>
    </Link>
  )
}
