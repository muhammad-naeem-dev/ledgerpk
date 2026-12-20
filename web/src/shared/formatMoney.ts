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

const dateTime = new Intl.DateTimeFormat('en-PK', { dateStyle: 'medium', timeStyle: 'short' })

/** The API sends UTC timestamps; this shows them in the browser's own time zone. */
export function formatDateTime(value: string | number): string {
  return dateTime.format(new Date(value))
}