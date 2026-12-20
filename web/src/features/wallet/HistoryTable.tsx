import { Empty, Flex, Table, Typography } from 'antd'
import type { TableProps } from 'antd'
import type { HistoryItem } from '../../api/types'
import { Amount } from '../../shared/Amount'
import { formatDateTime } from '../../shared/formatMoney'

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
          {item.counterpartyPhone && <Typography.Text type="secondary"> · {item.counterpartyPhone}</Typography.Text>}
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

/** The passbook rows, used on the home page (latest 5) and the passbook page (everything). */
export function HistoryTable({ items, loading }: { items: HistoryItem[] | undefined; loading: boolean }) {
  return (
    <Table<HistoryItem>
      rowKey="entryId"
      columns={columns}
      dataSource={items}
      loading={loading}
      pagination={false}
      locale={{ emptyText: <Empty description="No money in or out yet" /> }}
    />
  )
}
