import { Button, Card, Descriptions, Result, Typography } from 'antd'
import { useNavigate } from 'react-router'
import type { Recipient, TransferResponse } from '../../api/types'
import { formatDateTime, formatMoney } from '../../shared/formatMoney'

type ReceiptProps = {
  transfer: TransferResponse
  recipient: Recipient
  sentAt: number
  onSendAgain: () => void
}

/** Shown after a successful transfer: what was sent, to whom, when, and the id to quote to support. */
export function Receipt({ transfer, recipient, sentAt, onSendAgain }: ReceiptProps) {
  const navigate = useNavigate()
  return (
    <Card style={{ maxWidth: 560, margin: '0 auto' }}>
      <Result
        status="success"
        title={`${formatMoney(transfer.amount)} sent`}
        subTitle={`to ${recipient.fullName}`}
        extra={[
          <Button key="home" type="primary" onClick={() => navigate('/')}>
            Back to home
          </Button>,
          <Button key="again" onClick={onSendAgain}>
            Send again
          </Button>,
        ]}
      />
      <Descriptions
        column={1}
        items={[
          { key: 'to', label: 'To', children: `${recipient.fullName} (${recipient.phone})` },
          { key: 'amount', label: 'Amount', children: <span className="amount">{formatMoney(transfer.amount)}</span> },
          { key: 'time', label: 'Date and time', children: formatDateTime(sentAt) },
          { key: 'id', label: 'Transfer ID', children: <Typography.Text copyable>{transfer.transferId}</Typography.Text> },
        ]}
      />
    </Card>
  )
}