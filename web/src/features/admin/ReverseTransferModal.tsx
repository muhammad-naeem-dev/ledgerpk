import { useMutation, useQueryClient } from '@tanstack/react-query'
import { App, Button, Flex, Form, Input, Modal, Typography } from 'antd'
import { ApiError, errorMessage } from '../../api/client'
import { adminReverseTransfer } from '../../api/ledgerpk'
import type { AdminTransferRow, AdminUserRow } from '../../api/types'
import { formatMoney } from '../../shared/formatMoney'

type Props = { user: AdminUserRow; transfer: AdminTransferRow; onClose: () => void }

/** Moves the money of one transfer back to its sender. The original stays in the ledger; a new entry is added. */
export function ReverseTransferModal({ user, transfer, onClose }: Props) {
  const queryClient = useQueryClient()
  const { message } = App.useApp()
  const sender = transfer.direction === 'SENT' ? user.fullName : transfer.counterpartyName
  const receiver = transfer.direction === 'SENT' ? transfer.counterpartyName : user.fullName

  const reverse = useMutation({
    mutationFn: (reason: string) => adminReverseTransfer(transfer.transferId, reason),
    onSuccess: (result) => {
      message.success(`${formatMoney(result.amount)} moved back to ${sender}`)
      queryClient.invalidateQueries({ queryKey: ['admin-transfers'] })
      queryClient.invalidateQueries({ queryKey: ['admin-users'] })
      onClose()
    },
  })

  return (
    <Modal open title="Reverse transfer" onCancel={onClose} footer={null}>
      <Typography.Paragraph>
        <span className="amount">{formatMoney(transfer.amount)}</span> goes back from {receiver} to {sender}. The original
        transfer stays in the ledger and a new entry is added.
      </Typography.Paragraph>
      <Form<{ reason: string }> layout="vertical" requiredMark={false} onFinish={(values) => reverse.mutate(values.reason.trim())}>
        <Form.Item
          label="Reason"
          name="reason"
          rules={[{ required: true, whitespace: true, message: 'Write why, for the audit record' }, { max: 200 }]}
        >
          <Input.TextArea rows={3} maxLength={200} showCount placeholder="e.g. Sent to the wrong number" autoFocus />
        </Form.Item>
        {reverse.isError && (
          <Typography.Paragraph type="danger">
            {reverse.error instanceof ApiError && reverse.error.code === 'INSUFFICIENT_FUNDS'
              ? `${receiver} no longer has enough money to send this back.`
              : errorMessage(reverse.error)}
          </Typography.Paragraph>
        )}
        <Flex gap={8} justify="end">
          <Button onClick={onClose} disabled={reverse.isPending}>
            Cancel
          </Button>
          <Button type="primary" danger htmlType="submit" loading={reverse.isPending}>
            Reverse transfer
          </Button>
        </Flex>
      </Form>
    </Modal>
  )
}
