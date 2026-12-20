import type { HistoryItem, Recipient } from '../../api/types'

/** People this user sent money to, newest first, each once. Built from the passbook, so no extra request. */
export function recentPeople(items: HistoryItem[], limit = 8): Recipient[] {
  const seen = new Set<string>()
  const people: Recipient[] = []
  for (const item of items) {
    if (item.type === 'OUT' && item.counterpartyPhone && !seen.has(item.counterpartyPhone)) {
      seen.add(item.counterpartyPhone)
      people.push({ phone: item.counterpartyPhone, fullName: item.counterpartyName })
      if (people.length === limit) {
        break
      }
    }
  }
  return people
}
