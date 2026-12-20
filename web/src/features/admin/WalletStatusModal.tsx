import { useMutation, useQueryClient } from '@tanstack/react-query'
import { App, Button, Flex, Form, Input, Modal, Typography } from 'antd'
import { errorMessage } from '../../api/client'
import { adminSetWalletStatus } from '../../api/ledgerpk'
import type { AdminUserRow } from '../../api/types'

/** Freezes an active wallet or unfreezes a frozen one. The reason goes into the audit trail. */
export function WalletStatusModal({ user, onClose }: { user: AdminUserRow; onClose: () => void }) {
  const queryClient = useQueryClient()
  const { message } = App.useApp()
  const action = user.frozen ? 'unfreeze' : 'freeze'

  const change = useMutation({
    mutationFn: (reason: string) => adminSetWalletStatus(action, { phone: user.phone, reason: reason.trim() }),
    onSuccess: () => {
      message.success(`${user.fullName}'s wallet is now ${action === 'freeze' ? 'frozen' : 'active'}`)
      queryClient.invalidateQueries({ queryKey: ['admin-users'] })
      onClose()
    },
  })

  return (
    <Modal
      open
      title={action === 'freeze' ? `Freeze ${user.fullName}'s wallet` : `Unfreeze ${user.fullName}'s wallet`}
      onCancel={onClose}
      footer={null}
    >
      <Typography.Paragraph type="secondary">
        {action === 'freeze'
          ? 'While the wallet is frozen, no money can go out of it or come into it.'
          : 'The wallet will be able to send and receive money again.'}
      </Typography.Paragraph>
      <Form<{ reason: string }> layout="vertical" requiredMark={false} onFinish={(values) => change.mutate(values.reason)}>
        <Form.Item
          label="Reason (kept in the audit trail)"
          name="reason"
          rules={[{ required: true, whitespace: true, message: 'Write a reason' }, { max: 200 }]}
        >
          <Input.TextArea rows={3} autoFocus />
        </Form.Item>
        {change.isError && <Typography.Paragraph type="danger">{errorMessage(change.error)}</Typography.Paragraph>}
        <Flex gap={8} justify="end">
          <Button onClick={onClose} disabled={change.isPending}>
            Cancel
          </Button>
          <Button type="primary" danger={action === 'freeze'} htmlType="submit" loading={change.isPending}>
            {action === 'freeze' ? 'Freeze wallet' : 'Unfreeze wallet'}
          </Button>
        </Flex>
      </Form>
    </Modal>
  )
}
