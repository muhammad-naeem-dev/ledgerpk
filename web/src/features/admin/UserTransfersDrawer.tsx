import { useQuery } from '@tanstack/react-query'
import { Button, Drawer, Flex, Table, Tag, Typography } from 'antd'
import type { TableProps } from 'antd'
import { useState } from 'react'
import { errorMessage } from '../../api/client'
import { adminUserTransfers } from '../../api/ledgerpk'
import type { AdminTransferRow, AdminUserRow } from '../../api/types'
import { formatDateTime, formatMoney } from '../../shared/formatMoney'
import { ReverseTransferModal } from './ReverseTransferModal'

function StatusTag({ row }: { row: AdminTransferRow }) {
  if (row.reversed) {
    return <Tag color="purple">Reversed</Tag>
  }
  if (row.status === 'REJECTED') {
    return <Tag color="error">Rejected · {row.failureCode}</Tag>
  }
  return <Tag color={row.status === 'POSTED' ? 'success' : 'default'}>{row.status === 'POSTED' ? 'Completed' : 'Pending'}</Tag>
}

/** The latest 50 transfers of one user, with a way to reverse one. */
export function UserTransfersDrawer({ user, onClose }: { user: AdminUserRow; onClose: () => void }) {
  const [reversing, setReversing] = useState<AdminTransferRow | null>(null)
  const transfers = useQuery({
    queryKey: ['admin-transfers', user.userId],
    queryFn: () => adminUserTransfers(user.userId),
  })

  const columns: TableProps<AdminTransferRow>['columns'] = [
    { title: 'Date', dataIndex: 'createdAt', render: (value: string) => formatDateTime(value) },
    {
      title: 'With',
      key: 'counterparty',
      render: (_value, row) => (
        <Flex vertical>
          <span>
            {row.direction === 'SENT' ? 'To ' : 'From '}
            {row.counterpartyName}
          </span>
          <Typography.Text type="secondary">{row.counterpartyPhone}</Typography.Text>
        </Flex>
      ),
    },
    {
      title: 'Amount',
      dataIndex: 'amount',
      align: 'right',
      render: (value: number, row) => (
        <span className="amount">
          {row.direction === 'SENT' ? '−' : '+'}
          {formatMoney(value)}
        </span>
      ),
    },
    { title: 'Status', key: 'status', render: (_value, row) => <StatusTag row={row} /> },
    {
      title: '',
      key: 'actions',
      align: 'right',
      render: (_value, row) =>
        row.status === 'POSTED' && !row.reversed ? (
          <Button size="small" danger onClick={() => setReversing(row)}>
            Reverse
          </Button>
        ) : null,
    },
  ]

  return (
    <Drawer open title={`Transfers of ${user.fullName}`} size="large" onClose={onClose}>
      <Typography.Paragraph type="secondary">{user.phone} · latest 50, newest first</Typography.Paragraph>
      {transfers.isError && <Typography.Paragraph type="danger">{errorMessage(transfers.error)}</Typography.Paragraph>}
      <Table<AdminTransferRow>
        rowKey="transferId"
        size="small"
        columns={columns}
        dataSource={transfers.data}
        loading={transfers.isPending}
        pagination={false}
        locale={{ emptyText: 'No transfers yet' }}
      />
      {reversing && (
        <ReverseTransferModal
          key={reversing.transferId}
          user={user}
          transfer={reversing}
          onClose={() => setReversing(null)}
        />
      )}
    </Drawer>
  )
}
