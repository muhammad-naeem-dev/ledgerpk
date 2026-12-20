import type { FormRule } from 'antd'

/** Accepts 03001234567, 0300 1234567, 0300-1234567 or +923001234567, and returns +923001234567. */
export function normalizePhone(input: string): string {
  const compact = input.replace(/[\s-]/g, '')
  return compact.startsWith('0') ? `+92${compact.slice(1)}` : compact
}

export const phoneRules: FormRule[] = [
  { required: true, message: 'Enter your mobile number' },
  { pattern: /^(\+92|0)3\d{2}[\s-]?\d{7}$/, message: 'Use a mobile number like 0300 1234567' },
]

/** +923001234567 → "0300 1234567", the way people in Pakistan write a mobile number. */
export function formatPhone(phone: string): string {
  const local = phone.startsWith('+92') ? `0${phone.slice(3)}` : phone
  return local.length === 11 ? `${local.slice(0, 4)} ${local.slice(4)}` : local
}
