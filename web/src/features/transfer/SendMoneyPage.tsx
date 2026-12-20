import { RightOutlined } from '@ant-design/icons'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Alert, Button, Form, Input, Typography } from 'antd'
import { useState } from 'react'
import { useLocation } from 'react-router'
import { errorMessage } from '../../api/client'
import { findRecipient, getHistory, getMe, sendMoney } from '../../api/ledgerpk'
import type { Recipient, TransferResponse } from '../../api/types'
import { Details } from '../../shared/Details'
import { formatMoney } from '../../shared/formatMoney'
import { PageHeader } from '../../shared/PageHeader'
import { PersonAvatar } from '../../shared/PersonAvatar'
import { formatPhone, normalizePhone, phoneRules } from '../../shared/phone'
import { Sheet } from '../../shared/Sheet'
import { Receipt } from './Receipt'
import { recentPeople } from './recentPeople'

const MAX_TRANSFER_PAISA = 10_000_000   // Rs 100,000, the same limit the API checks
const QUICK_AMOUNTS = [500, 1_000, 5_000]   // rupees

/** A fresh flow each time the page is opened, also from the tab bar while a receipt is showing. */
export function SendMoneyPage() {
  const location = useLocation()
  const start = (location.state as { recipient?: Recipient } | null)?.recipient ?? null
  return <SendFlow key={location.key} start={start} />
}

/** Who, how much, then confirm in a sheet. Money moves only from the confirm sheet. */
function SendFlow({ start }: { start: Recipient | null }) {
  const queryClient = useQueryClient()
  const me = useQuery({ queryKey: ['me'], queryFn: getMe })
  const recent = useQuery({ queryKey: ['history', 'recent'], queryFn: () => getHistory(undefined, 20) })
  const [recipient, setRecipient] = useState<Recipient | null>(start)
  const [amount, setAmount] = useState(0)   // paisa
  const [idempotencyKey, setIdempotencyKey] = useState<string | null>(null)   // set while the confirm sheet is open
  const [receipt, setReceipt] = useState<{ transfer: TransferResponse; sentAt: number } | null>(null)

  if (receipt && recipient) {
    return (
      <Receipt
        transfer={receipt.transfer}
        recipient={recipient}
        sentAt={receipt.sentAt}
        onSendAgain={() => {
          setReceipt(null)
          setAmount(0)
        }}
      />
    )
  }

  return (
    <>
      {me.data?.frozen && (
        <Alert type="warning" showIcon style={{ marginBottom: 12 }} title="Your wallet is frozen, so money cannot be sent." />
      )}

      {!recipient ? (
        <RecipientStep
          people={recentPeople(recent.data?.items ?? [])}
          myPhone={me.data?.phone}
          onChosen={setRecipient}
        />
      ) : (
        <AmountStep
          recipient={recipient}
          balance={me.data?.balance ?? 0}
          initialPaisa={amount}
          onBack={() => setRecipient(null)}
          onReview={(paisa) => {
            setAmount(paisa)
            setIdempotencyKey(crypto.randomUUID())   // one key per payment, made when the confirm sheet opens
          }}
        />
      )}

      {idempotencyKey && recipient && (
        <ConfirmSheet
          key={idempotencyKey}
          idempotencyKey={idempotencyKey}
          recipient={recipient}
          amount={amount}
          balance={me.data?.balance ?? 0}
          onClose={() => setIdempotencyKey(null)}
          onSent={(transfer) => {
            setIdempotencyKey(null)
            setReceipt({ transfer, sentAt: Date.now() })
            queryClient.invalidateQueries({ queryKey: ['me'] })
            queryClient.invalidateQueries({ queryKey: ['history'] })
          }}
        />
      )}
    </>
  )
}

type RecipientStepProps = { people: Recipient[]; myPhone: string | undefined; onChosen: (recipient: Recipient) => void }

function RecipientStep({ people, myPhone, onChosen }: RecipientStepProps) {
  const lookup = useMutation({ mutationFn: (phone: string) => findRecipient(phone), onSuccess: onChosen })

  return (
    <>
      <PageHeader title="Send money" />
      <Form<{ phone: string }>
        layout="vertical"
        size="large"
        requiredMark={false}
        onFinish={(values) => lookup.mutate(normalizePhone(values.phone))}
      >
        <Form.Item
          label="Mobile number"
          name="phone"
          rules={[
            ...phoneRules,
            {
              validator: (_rule, value: string | undefined) =>
                value && normalizePhone(value) === myPhone
                  ? Promise.reject(new Error('You cannot send money to yourself'))
                  : Promise.resolve(),
            },
          ]}
        >
          <Input placeholder="0300 1234567" inputMode="tel" autoComplete="tel" autoFocus />
        </Form.Item>
        {lookup.isError && <Typography.Paragraph type="danger">{errorMessage(lookup.error)}</Typography.Paragraph>}
        <Button type="primary" htmlType="submit" block loading={lookup.isPending}>
          Continue
        </Button>
      </Form>

      {people.length > 0 && (
        <section className="section">
          <div className="section-head">
            <h2 className="section-title">Recent</h2>
          </div>
          <div className="card list">
            {people.map((person) => (
              <button type="button" className="row" key={person.phone} onClick={() => onChosen(person)}>
                <PersonAvatar name={person.fullName} />
                <span className="row-main">
                  <span className="row-title">{person.fullName}</span>
                  <span className="row-sub">{formatPhone(person.phone)}</span>
                </span>
                <RightOutlined className="muted" />
              </button>
            ))}
          </div>
        </section>
      )}
    </>
  )
}

/** "1,250.5" → 125050 paisa. Null while nothing usable is typed. */
function toPaisa(text: string): number | null {
  const value = Number.parseFloat(text)
  return Number.isFinite(value) && value > 0 ? Math.round(value * 100) : null
}

function amountProblem(paisa: number, balance: number): string | null {
  if (paisa < 100) {
    return 'The smallest amount is Rs 1.00'
  }
  if (paisa > MAX_TRANSFER_PAISA) {
    return `The largest amount is ${formatMoney(MAX_TRANSFER_PAISA)}`
  }
  if (paisa > balance) {
    return 'This is more than your balance'
  }
  return null
}

type AmountStepProps = {
  recipient: Recipient
  balance: number
  initialPaisa: number
  onBack: () => void
  onReview: (paisa: number) => void
}

function AmountStep({ recipient, balance, initialPaisa, onBack, onReview }: AmountStepProps) {
  const [text, setText] = useState(initialPaisa ? String(initialPaisa / 100) : '')
  const paisa = toPaisa(text)
  const problem = paisa === null ? null : amountProblem(paisa, balance)

  return (
    <>
      <PageHeader title="Amount" back={onBack} />
      <div className="card to-card">
        <PersonAvatar name={recipient.fullName} size={44} />
        <div style={{ minWidth: 0 }}>
          <div className="muted small">Sending to</div>
          <div style={{ fontWeight: 650 }}>{recipient.fullName}</div>
          <div className="muted small">{formatPhone(recipient.phone)}</div>
        </div>
      </div>

      <form
        onSubmit={(event) => {
          event.preventDefault()
          if (paisa !== null && !problem) {
            onReview(paisa)
          }
        }}
      >
        <label className="amount-field">
          <span>Rs</span>
          <input
            value={text}
            onChange={(event) => {
              const next = event.target.value.replace(/,/g, '')
              if (/^\d{0,7}(\.\d{0,2})?$/.test(next)) {
                setText(next)   // digits with at most 2 decimals; anything else is ignored
              }
            }}
            inputMode="decimal"
            placeholder="0"
            aria-label="Amount in rupees"
            style={{ width: `${Math.max(text.length, 1) + 0.3}ch` }}   // grows with the digits, so the amount stays centred
            autoFocus
          />
        </label>
        <div className="center muted small amount">Balance {formatMoney(balance)}</div>

        <div className="chips">
          {QUICK_AMOUNTS.map((rupees) => (
            <button type="button" className="chip amount" key={rupees} onClick={() => setText(String(rupees))}>
              Rs {rupees.toLocaleString('en-PK')}
            </button>
          ))}
        </div>

        {problem && <div className="field-error">{problem}</div>}
        <Button type="primary" size="large" htmlType="submit" block disabled={paisa === null || problem !== null}>
          Review
        </Button>
      </form>
    </>
  )
}

type ConfirmSheetProps = {
  idempotencyKey: string
  recipient: Recipient
  amount: number
  balance: number
  onClose: () => void
  onSent: (transfer: TransferResponse) => void
}

function ConfirmSheet({ idempotencyKey, recipient, amount, balance, onClose, onSent }: ConfirmSheetProps) {
  const send = useMutation({
    // A retry after a network error reuses the same key, so the server never moves the money twice.
    mutationFn: () => sendMoney(idempotencyKey, { toPhone: recipient.phone, amount }),
    onSuccess: onSent,
  })

  return (
    <Sheet title="Confirm payment" onClose={send.isPending ? undefined : onClose}>
      <div className="to-card" style={{ padding: '4px 0' }}>
        <PersonAvatar name={recipient.fullName} size={48} />
        <div>
          <div style={{ fontWeight: 650 }}>{recipient.fullName}</div>
          <div className="muted small">{formatPhone(recipient.phone)}</div>
        </div>
      </div>
      <Details
        items={[
          { label: 'Amount', value: <span className="amount">{formatMoney(amount)}</span> },
          { label: 'Fee', value: <span className="amount">{formatMoney(0)}</span> },
          { label: 'Balance after', value: <span className="amount">{formatMoney(balance - amount)}</span> },
        ]}
      />
      {send.isError && <Typography.Paragraph type="danger">{errorMessage(send.error)}</Typography.Paragraph>}
      <Button type="primary" size="large" block loading={send.isPending} onClick={() => send.mutate()}>
        Send {formatMoney(amount)}
      </Button>
    </Sheet>
  )
}
