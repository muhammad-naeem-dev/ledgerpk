import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Button, Card, Descriptions, Flex, Form, Input, InputNumber, Steps, Typography } from 'antd'
import { useState } from 'react'
import { errorMessage } from '../../api/client'
import { findRecipient, getMe, sendMoney } from '../../api/ledgerpk'
import type { Recipient } from '../../api/types'
import { formatMoney } from '../../shared/formatMoney'
import { normalizePhone, phoneRules } from '../../shared/phone'
import { Receipt } from './Receipt'

const MAX_TRANSFER_PAISA = 10_000_000   // Rs 100,000, the same limit the API checks

/** Three steps: who, how much, review. Money moves only from the review step. */
export function SendMoneyPage() {
  const queryClient = useQueryClient()
  const me = useQuery({ queryKey: ['me'], queryFn: getMe })
  const [step, setStep] = useState(0)
  const [recipient, setRecipient] = useState<Recipient | null>(null)
  const [amount, setAmount] = useState(0)   // paisa
  const [idempotencyKey, setIdempotencyKey] = useState('')

  const lookup = useMutation({
    mutationFn: (phone: string) => findRecipient(phone),
    onSuccess: (found) => {
      setRecipient(found)
      setStep(1)
    },
  })

  const send = useMutation({
    // A retry after a network error reuses the same key, so the server never moves the money twice.
    mutationFn: () => sendMoney(idempotencyKey, { toPhone: recipient!.phone, amount }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['me'] })
      queryClient.invalidateQueries({ queryKey: ['history'] })
    },
  })

  function startAgain() {
    lookup.reset()
    send.reset()
    setRecipient(null)
    setAmount(0)
    setStep(0)
  }

  if (send.isSuccess && recipient) {
    return <Receipt transfer={send.data} recipient={recipient} sentAt={send.submittedAt} onSendAgain={startAgain} />
  }

  const balance = me.data?.balance ?? 0

  return (
    <Card title="Send money" style={{ maxWidth: 560, margin: '0 auto' }}>
      <Steps current={step} items={[{ title: 'Recipient' }, { title: 'Amount' }, { title: 'Review' }]} style={{ marginBottom: 32 }} />

      {step === 0 && (
        <Form<{ phone: string }>
          layout="vertical"
          requiredMark={false}
          initialValues={{ phone: recipient?.phone }}
          onFinish={(values) => lookup.mutate(normalizePhone(values.phone))}
        >
          <Form.Item
            label="Recipient's mobile number"
            name="phone"
            rules={[
              ...phoneRules,
              {
                validator: (_rule, value: string | undefined) =>
                  value && normalizePhone(value) === me.data?.phone
                    ? Promise.reject(new Error('You cannot send money to yourself'))
                    : Promise.resolve(),
              },
            ]}
          >
            <Input placeholder="0300 1234567" inputMode="tel" autoFocus />
          </Form.Item>
          {lookup.isError && <Typography.Paragraph type="danger">{errorMessage(lookup.error)}</Typography.Paragraph>}
          <Button type="primary" htmlType="submit" loading={lookup.isPending}>
            Next
          </Button>
        </Form>
      )}

      {step === 1 && recipient && (
        <Form<{ rupees: number }>
          layout="vertical"
          requiredMark={false}
          initialValues={{ rupees: amount ? amount / 100 : undefined }}
          onFinish={(values) => {
            setAmount(Math.round(values.rupees * 100))
            setIdempotencyKey(crypto.randomUUID())   // one key per payment, made when the review opens
            setStep(2)
          }}
        >
          <Typography.Paragraph>
            Sending to <strong>{recipient.fullName}</strong> ({recipient.phone})
          </Typography.Paragraph>
          <Form.Item
            label="Amount"
            name="rupees"
            extra={<span className="amount">Available: {formatMoney(balance)}</span>}
            rules={[
              { required: true, message: 'Enter an amount' },
              {
                validator: (_rule, value: number | undefined) => {
                  if (value === undefined || value === null) {
                    return Promise.resolve()
                  }
                  const paisa = Math.round(value * 100)
                  if (paisa < 100) {
                    return Promise.reject(new Error('The smallest amount is Rs 1.00'))
                  }
                  if (paisa > MAX_TRANSFER_PAISA) {
                    return Promise.reject(new Error(`The largest amount is ${formatMoney(MAX_TRANSFER_PAISA)}`))
                  }
                  if (paisa > balance) {
                    return Promise.reject(new Error('This is more than your balance'))
                  }
                  return Promise.resolve()
                },
              },
            ]}
          >
            <InputNumber prefix="Rs" precision={2} min={0} controls={false} style={{ width: '100%' }} autoFocus />
          </Form.Item>
          <Flex gap={8}>
            <Button onClick={() => setStep(0)}>Back</Button>
            <Button type="primary" htmlType="submit">
              Review
            </Button>
          </Flex>
        </Form>
      )}

      {step === 2 && recipient && (
        <>
          <Descriptions
            column={1}
            bordered
            items={[
              { key: 'to', label: 'To', children: `${recipient.fullName} (${recipient.phone})` },
              { key: 'amount', label: 'Amount', children: <strong className="amount">{formatMoney(amount)}</strong> },
              { key: 'after', label: 'Balance after', children: <span className="amount">{formatMoney(balance - amount)}</span> },
            ]}
            style={{ marginBottom: 24 }}
          />
          {send.isError && <Typography.Paragraph type="danger">{errorMessage(send.error)}</Typography.Paragraph>}
          <Flex gap={8}>
            <Button onClick={() => setStep(1)} disabled={send.isPending}>
              Back
            </Button>
            <Button type="primary" loading={send.isPending} onClick={() => send.mutate()}>
              Send {formatMoney(amount)}
            </Button>
          </Flex>
        </>
      )}
    </Card>
  )
}