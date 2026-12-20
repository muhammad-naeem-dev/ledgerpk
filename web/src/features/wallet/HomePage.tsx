import { useQuery } from '@tanstack/react-query'
import { Button, Card, Flex, Skeleton, Statistic, Typography } from 'antd'
import { useNavigate } from 'react-router'
import { errorMessage } from '../../api/client'
import { getHistory, getMe } from '../../api/ledgerpk'
import { formatMoney } from '../../shared/formatMoney'
import { HistoryTable } from './HistoryTable'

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

      <Card
        title="Recent activity"
        extra={<Button type="link" onClick={() => navigate('/passbook')}>View all</Button>}
      >
        {recent.isError ? (
          <Typography.Text type="danger">{errorMessage(recent.error)}</Typography.Text>
        ) : (
          <HistoryTable items={recent.data?.items} loading={recent.isPending} />
        )}
      </Card>
    </Flex>
  )
}
