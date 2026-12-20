import { keepPreviousData, useMutation, useQuery } from '@tanstack/react-query'
import { Button, Card, Flex, Input, Result, Table, Tag, Typography } from 'antd'
import type { TableProps } from 'antd'
import { useState } from 'react'
import { Navigate } from 'react-router'
import { errorMessage } from '../../api/client'
import { adminListUsers, getMe, runReconciliation } from '../../api/ledgerpk'
import type { AdminUserRow } from '../../api/types'
import { formatDateTime, formatMoney } from '../../shared/formatMoney'
import { PageHeader } from '../../shared/PageHeader'
import { TopUpModal } from './TopUpModal'
import { UserTransfersDrawer } from './UserTransfersDrawer'
import { WalletStatusModal } from './WalletStatusModal'

const PAGE_SIZE = 20

/** Admin only: the books check and the users table. The API refuses non-admins too; this only hides the page. */
export function AdminPage() {
  const me = useQuery({ queryKey: ['me'], queryFn: getMe })
  if (me.isSuccess && me.data.role !== 'ADMIN') {
    return <Navigate to="/" replace />
  }
  return (
    <Flex vertical gap={24}>
      <PageHeader title="Admin" back="/account" />
      <ReconciliationCard />
      <UsersCard />
    </Flex>
  )
}

function ReconciliationCard() {
  const check = useMutation({ mutationFn: runReconciliation })

  return (
    <Card
      title="Books check"
      extra={
        <Button onClick={() => check.mutate()} loading={check.isPending}>
          Run now
        </Button>
      }
    >
      {check.isIdle && (
        <Typography.Text type="secondary">
          Compares every balance with the sum of its ledger entries, and checks that every transaction balances.
          It also runs by itself every night at 02:00.
        </Typography.Text>
      )}
      {check.isError && <Typography.Text type="danger">{errorMessage(check.error)}</Typography.Text>}
      {check.isSuccess &&
        (check.data.ok ? (
          <Result
            status="success"
            title="The books balance"
            subTitle={`${check.data.accountsChecked} accounts checked at ${formatDateTime(check.data.checkedAt)}`}
          />
        ) : (
          <Result
            status="error"
            title="The books do not balance"
            subTitle={`${check.data.accountMismatches.length} account(s) and ${check.data.unbalancedTransactions.length} transaction(s) need a look`}
          />
        ))}
    </Card>
  )
}

function UsersCard() {
  const [query, setQuery] = useState('')
  const [page, setPage] = useState(0)
  const [topUpFor, setTopUpFor] = useState<AdminUserRow | null>(null)
  const [statusFor, setStatusFor] = useState<AdminUserRow | null>(null)
  const [transfersFor, setTransfersFor] = useState<AdminUserRow | null>(null)

  const users = useQuery({
    queryKey: ['admin-users', query, page],
    queryFn: () => adminListUsers(query, page, PAGE_SIZE),
    placeholderData: keepPreviousData,   // keep the old page on screen while the next one loads
  })

  const columns: TableProps<AdminUserRow>['columns'] = [
    {
      title: 'Name',
      dataIndex: 'fullName',
      render: (_value, user) => (
        <Flex gap={8} align="center">
          {user.fullName}
          {user.role === 'ADMIN' && <Tag>Admin</Tag>}
        </Flex>
      ),
    },
    { title: 'Phone', dataIndex: 'phone' },
    {
      title: 'Balance',
      dataIndex: 'balance',
      align: 'right',
      render: (value: number) => <span className="amount">{formatMoney(value)}</span>,
    },
    {
      title: 'Wallet',
      dataIndex: 'frozen',
      render: (frozen: boolean) => (frozen ? <Tag color="warning">Frozen</Tag> : <Tag>Active</Tag>),
    },
    {
      title: '',
      key: 'actions',
      align: 'right',
      render: (_value, user) => (
        <Flex gap={8} justify="end">
          <Button size="small" onClick={() => setTransfersFor(user)}>
            Transfers
          </Button>
          <Button size="small" onClick={() => setTopUpFor(user)} disabled={user.frozen}>
            Top up
          </Button>
          <Button size="small" onClick={() => setStatusFor(user)}>
            {user.frozen ? 'Unfreeze' : 'Freeze'}
          </Button>
        </Flex>
      ),
    },
  ]

  return (
    <Card title="Users">
      <Input.Search
        placeholder="Search by name or phone"
        allowClear
        onSearch={(value) => {
          setQuery(value)
          setPage(0)
        }}
        style={{ maxWidth: 360, marginBottom: 16 }}
      />
      {users.isError ? (
        <Typography.Text type="danger">{errorMessage(users.error)}</Typography.Text>
      ) : (
        <Table<AdminUserRow>
          rowKey="userId"
          scroll={{ x: 760 }}
          columns={columns}
          dataSource={users.data?.items}
          loading={users.isFetching}
          pagination={{
            current: page + 1,
            pageSize: PAGE_SIZE,
            total: users.data?.total ?? 0,
            showSizeChanger: false,
            onChange: (next) => setPage(next - 1),
          }}
        />
      )}
      {topUpFor && <TopUpModal key={topUpFor.userId} user={topUpFor} onClose={() => setTopUpFor(null)} />}
      {statusFor && <WalletStatusModal key={statusFor.userId} user={statusFor} onClose={() => setStatusFor(null)} />}
      {transfersFor && (
        <UserTransfersDrawer key={transfersFor.userId} user={transfersFor} onClose={() => setTransfersFor(null)} />
      )}
    </Card>
  )
}
