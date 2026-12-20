import { useMutation, useQueryClient } from '@tanstack/react-query'
import { App, Button, Flex, Form, InputNumber, Modal, Typography } from 'antd'
import { useState } from 'react'
import { errorMessage } from '../../api/client'
import { adminTopUp } from '../../api/ledgerpk'
import type { AdminUserRow } from '../../api/types'
import { formatMoney } from '../../shared/formatMoney'

const MAX_TOP_UP_PAISA = 10_000_000   // Rs 100,000, the same limit the API checks

/** Adds mock money to one user's wallet. Opened fresh for each top-up, so each gets its own idempotency key. */
export function TopUpModal({ user, onClose }: { user: AdminUserRow; onClose: () => void }) {
  const queryClient = useQueryClient()
  const { message } = App.useApp()
  const [idempotencyKey] = useState(() => crypto.randomUUID())   // a retry after a network error reuses it

  const topUp = useMutation({
    mutationFn: (amount: number) => adminTopUp(idempotencyKey, { phone: user.phone, amount }),
    onSuccess: (result) => {
      message.success(`${formatMoney(result.amount)} added to ${user.fullName}'s wallet`)
      queryClient.invalidateQueries({ queryKey: ['admin-users'] })
      onClose()
    },
  })

  return (
    <Modal open title={`Top up ${user.fullName}`} onCancel={onClose} footer={null}>
      <Typography.Paragraph type="secondary">
        {user.phone} · current balance <span className="amount">{formatMoney(user.balance)}</span>
      </Typography.Paragraph>
      <Form<{ rupees: number }>
        layout="vertical"
        requiredMark={false}
        onFinish={(values) => topUp.mutate(Math.round(values.rupees * 100))}
      >
        <Form.Item
          label="Amount"
          name="rupees"
          rules={[
            { required: true, message: 'Enter an amount' },
            {
              validator: (_rule, value: number | undefined) => {
                if (value === undefined || value === null) {
                  return Promise.resolve()
                }
                const paisa = Math.round(value * 100)
                if (paisa < 100 || paisa > MAX_TOP_UP_PAISA) {
                  return Promise.reject(new Error(`Use an amount from Rs 1.00 to ${formatMoney(MAX_TOP_UP_PAISA)}`))
                }
                return Promise.resolve()
              },
            },
          ]}
        >
          <InputNumber prefix="Rs" precision={2} min={0} controls={false} style={{ width: '100%' }} autoFocus />
        </Form.Item>
        {topUp.isError && <Typography.Paragraph type="danger">{errorMessage(topUp.error)}</Typography.Paragraph>}
        <Flex gap={8} justify="end">
          <Button onClick={onClose} disabled={topUp.isPending}>
            Cancel
          </Button>
          <Button type="primary" htmlType="submit" loading={topUp.isPending}>
            Add money
          </Button>
        </Flex>
      </Form>
    </Modal>
  )
}
