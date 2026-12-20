// Shapes of the JSON the LedgerPK API returns. Amounts are integer paisa.

export type LoginResponse = {
  accessToken: string
  tokenType: string
  expiresIn: number
}

export type SignupResponse = {
  userId: string
  walletId: string
}

export type Me = {
  userId: string
  phone: string
  fullName: string
  walletId: string
  balance: number
}

export type HistoryItem = {
  entryId: number
  transactionId: string
  type: 'IN' | 'OUT'
  amount: number
  description: string
  counterpartyName: string
  counterpartyPhone: string | null
  createdAt: string
}

export type HistoryPage = {
  items: HistoryItem[]
  nextCursor: number | null
}