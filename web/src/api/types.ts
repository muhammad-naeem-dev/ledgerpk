// Shapes of the JSON the LedgerPK API returns. Amounts are integer paisa.

export type LoginResponse = {
  accessToken: string
  tokenType: string
  expiresIn: number
}

/** A one-time code was sent by SMS. Send challengeId back with the code. */
export type OtpSent = {
  challengeId: string
  sentTo: string
  expiresInSeconds: number
  resendInSeconds: number
}

export type Me = {
  userId: string
  phone: string
  fullName: string
  walletId: string
  balance: number
  role: 'USER' | 'ADMIN'
  frozen: boolean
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

export type Recipient = {
  phone: string
  fullName: string
}

export type TransferResponse = {
  transferId: string
  status: 'POSTED' | 'REJECTED'
  amount: number
  transactionId: string | null
  failureCode: string | null
}

export type NotificationItem = {
  id: string
  message: string
  createdAt: string
}

export type AdminUserRow = {
  userId: string
  phone: string
  fullName: string
  role: 'USER' | 'ADMIN'
  walletId: string | null
  balance: number
  frozen: boolean
}

export type AdminUsersPage = {
  items: AdminUserRow[]
  page: number
  size: number
  total: number
}

export type TopUpResponse = {
  topUpId: string
  transactionId: string
  walletId: string
  amount: number
}

export type WalletStatusResponse = {
  walletId: string
  status: 'ACTIVE' | 'FROZEN'
  changed: boolean
}

export type ReconciliationReport = {
  ok: boolean
  checkedAt: string
  accountsChecked: number
  accountMismatches: {
    accountId: string
    postedDebits: number
    postedCredits: number
    entryDebits: number
    entryCredits: number
  }[]
  unbalancedTransactions: string[]
}

/** One transfer of the user an admin is looking at, from that user's side. */
export type AdminTransferRow = {
  transferId: string
  createdAt: string
  direction: 'SENT' | 'RECEIVED'
  counterpartyName: string
  counterpartyPhone: string
  amount: number
  status: 'PENDING' | 'POSTED' | 'REJECTED'
  failureCode: string | null
  reversed: boolean
}

export type ReversalResponse = {
  reversalId: string
  transferId: string
  amount: number
  transactionId: string
}
