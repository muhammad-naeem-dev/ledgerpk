import { useQuery, useQueryClient } from '@tanstack/react-query'
import { useCallback, useEffect, useState } from 'react'
import { getNotifications } from '../api/ledgerpk'

// Which notifications are "new" is remembered in this browser only.
// A server-side read flag would follow the user across devices; that can come later.
function seenAtKey(userId: string) {
  return `ledgerpk.notificationsSeenAt.${userId}`
}

/** The user's notifications, checked every 30 seconds, and which of them are new. */
export function useNotifications(userId: string) {
  const queryClient = useQueryClient()
  const [seenAt, setSeenAt] = useState(() => Number(localStorage.getItem(seenAtKey(userId)) ?? 0))
  const query = useQuery({ queryKey: ['notifications'], queryFn: getNotifications, refetchInterval: 30_000 })

  const items = query.data ?? []
  const unread = items.filter((item) => Date.parse(item.createdAt) > seenAt).length
  const newestId = items[0]?.id

  // A new notification usually means money arrived, so refresh the balance and the passbook too.
  useEffect(() => {
    if (newestId) {
      queryClient.invalidateQueries({ queryKey: ['me'] })
      queryClient.invalidateQueries({ queryKey: ['history'] })
    }
  }, [newestId, queryClient])

  const markAllSeen = useCallback(() => {
    const now = Date.now()
    localStorage.setItem(seenAtKey(userId), String(now))
    setSeenAt(now)
  }, [userId])

  return { query, items, seenAt, unread, markAllSeen }
}
