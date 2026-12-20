const pkr = new Intl.NumberFormat('en-PK', {
  style: 'currency',
  currency: 'PKR',
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
})

/** The API sends whole paisa. They are turned into rupees only here, for display: 24000 → "Rs 240.00". */
export function formatMoney(paisa: number): string {
  return pkr.format(paisa / 100)
}

const rupeeGroups = new Intl.NumberFormat('en-PK', { maximumFractionDigits: 0 })

/** The parts of an amount, for showing the rupees large and the paisa small: 1234550 → { rupees: "12,345", paisa: "50" }. */
export function moneyParts(paisa: number): { rupees: string; paisa: string } {
  return { rupees: rupeeGroups.format(Math.floor(paisa / 100)), paisa: String(paisa % 100).padStart(2, '0') }
}

const dateTime = new Intl.DateTimeFormat('en-PK', { dateStyle: 'medium', timeStyle: 'short' })

/** The API sends UTC timestamps; this shows them in the browser's own time zone. */
export function formatDateTime(value: string | number): string {
  return dateTime.format(new Date(value))
}

const time = new Intl.DateTimeFormat('en-PK', { timeStyle: 'short' })
const day = new Intl.DateTimeFormat('en-PK', { day: 'numeric', month: 'short', year: 'numeric' })

export function formatTime(value: string | number): string {
  return time.format(new Date(value))
}

/** "Today", "Yesterday" or a date, for grouping a list by day. */
export function dayLabel(value: string | number): string {
  const date = new Date(value)
  const today = new Date()
  const yesterday = new Date(today.getFullYear(), today.getMonth(), today.getDate() - 1)
  if (date.toDateString() === today.toDateString()) {
    return 'Today'
  }
  if (date.toDateString() === yesterday.toDateString()) {
    return 'Yesterday'
  }
  return day.format(date)
}
