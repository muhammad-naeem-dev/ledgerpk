import { useQuery } from '@tanstack/react-query'
import { Button, Card, Empty, Flex, Skeleton, Statistic, Table, Typography } from 'antd'
import type { TableProps } from 'antd'
import { useNavigate } from 'react-router'
import { errorMessage } from '../../api/client'
import { getHistory, getMe } from '../../api/ledgerpk'
import type { HistoryItem } from '../../api/types'
import { Amount } from '../../shared/Amount'
import { formatDateTime, formatMoney } from '../../shared/formatMoney'

const columns: TableProps<HistoryItem>['columns'] = [
  {
    title: 'Date',
    dataIndex: 'createdAt',
    width: 190,
    render: (value: string) => formatDateTime(value),
  },
  {
    title: 'Details',
    key: 'details',
    render: (_value, item) => (
      <Flex vertical>
        <span>
          {item.type === 'IN' ? 'From' : 'To'} {item.counterpartyName}
        </span>
        <Typography.Text type="secondary">{item.description}</Typography.Text>
      </Flex>
    ),
  },
  {
    title: 'Amount',
    dataIndex: 'amount',
    align: 'right',
    render: (_value, item) => <Amount type={item.type} paisa={item.amount} />,
  },
]

export function HomePage() {
  const navigate = useNavigate()
  const me = useQuery({ queryKey: ['me'], queryFn: getMe })
  const recent = useQuery({ queryKey: ['history', 'recent'], queryFn: () => getHistory(undefined, 5) })

  return (
    <Flex vertical gap={24}>
      <Card>
        {me.isPending && <Skeleton active title={false} paragraph={{ rows: 2 }} />}
        {me.isError && <Typography.Text type="danger">{errorMessage(me.error)}</Typography.Text>}
        {me.isSuccess && (
          <Flex justify="space-between" align="center" wrap gap={16}>
            <Statistic className="amount" title="Available balance" value={formatMoney(me.data.balance)} />
            <Button type="primary" size="large" onClick={() => navigate('/send')}>
              Send money
            </Button>
          </Flex>
        )}
      </Card>

      <Card title="Recent activity">
        {recent.isError ? (
          <Typography.Text type="danger">{errorMessage(recent.error)}</Typography.Text>
        ) : (
          <Table<HistoryItem>
            rowKey="entryId"
            columns={columns}
            dataSource={recent.data?.items}
            loading={recent.isPending}
            pagination={false}
            locale={{ emptyText: <Empty description="No money in or out yet" /> }}
          />
        )}
      </Card>
    </Flex>
  )
}