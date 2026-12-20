import { CheckOutlined, ShareAltOutlined } from '@ant-design/icons'
import { App, Button, Flex, Typography } from 'antd'
import { useNavigate } from 'react-router'
import type { Recipient, TransferResponse } from '../../api/types'
import { Details } from '../../shared/Details'
import { formatDateTime, formatMoney } from '../../shared/formatMoney'
import { formatPhone } from '../../shared/phone'
import { shareText } from '../../shared/share'

type ReceiptProps = {
  transfer: TransferResponse
  recipient: Recipient
  sentAt: number
  onSendAgain: () => void
}

/** Shown after a successful transfer: what was sent, to whom, when, and the id to quote to support. */
export function Receipt({ transfer, recipient, sentAt, onSendAgain }: ReceiptProps) {
  const navigate = useNavigate()
  const { message } = App.useApp()

  async function share() {
    const text = [
      'LedgerPK payment receipt',
      `${formatMoney(transfer.amount)} sent to ${recipient.fullName} (${formatPhone(recipient.phone)})`,
      formatDateTime(sentAt),
      `Transfer ID: ${transfer.transferId}`,
    ].join('\n')
    if ((await shareText('LedgerPK receipt', text)) === 'copied') {
      message.success('Receipt copied')
    }
  }

  return (
    <div className="receipt" role="status">
      <div className="receipt-icon" aria-hidden="true">
        <CheckOutlined />
      </div>
      <div className="muted">Payment sent</div>
      <div className="receipt-amount amount">{formatMoney(transfer.amount)}</div>
      <div>
        to <strong>{recipient.fullName}</strong>
      </div>
      <Details
        items={[
          { label: 'Mobile number', value: formatPhone(recipient.phone) },
          { label: 'Date and time', value: formatDateTime(sentAt) },
          {
            label: 'Transfer ID',
            value: (
              <Typography.Text copyable={{ text: transfer.transferId }} style={{ fontWeight: 550 }}>
                {transfer.transferId.slice(0, 8)}…
              </Typography.Text>
            ),
          },
        ]}
      />
      <Flex vertical gap={8}>
        <Button type="primary" size="large" block onClick={() => navigate('/')}>
          Done
        </Button>
        <Button size="large" block icon={<ShareAltOutlined />} onClick={share}>
          Share receipt
        </Button>
        <Button type="link" onClick={onSendAgain}>
          Send more to {recipient.fullName.split(' ')[0]}
        </Button>
      </Flex>
    </div>
  )
}
