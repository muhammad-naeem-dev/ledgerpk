import { useInfiniteQuery } from '@tanstack/react-query'
import { Button, Segmented, Typography } from 'antd'
import { useState } from 'react'
import { errorMessage } from '../../api/client'
import { getHistory } from '../../api/ledgerpk'
import { PageHeader } from '../../shared/PageHeader'
import { ActivityList } from './ActivityList'

type Filter = 'ALL' | 'IN' | 'OUT'

const filters: { label: string; value: Filter }[] = [
  { label: 'All', value: 'ALL' },
  { label: 'Money in', value: 'IN' },
  { label: 'Money out', value: 'OUT' },
]

/** Every movement of the user's money, newest first, 20 at a time (cursor pagination). */
export function PassbookPage() {
  const [filter, setFilter] = useState<Filter>('ALL')
  const history = useInfiniteQuery({
    queryKey: ['history', 'pages'],
    queryFn: ({ pageParam }) => getHistory(pageParam),
    initialPageParam: undefined as number | undefined,
    getNextPageParam: (lastPage) => lastPage.nextCursor ?? undefined,
  })

  const items = history.data?.pages.flatMap((page) => page.items) ?? []
  const shown = filter === 'ALL' ? items : items.filter((item) => item.type === filter)

  return (
    <>
      <PageHeader title="Passbook" />
      <Segmented<Filter> block options={filters} value={filter} onChange={setFilter} style={{ marginBottom: 16 }} />
      {history.isError && <Typography.Paragraph type="danger">{errorMessage(history.error)}</Typography.Paragraph>}
      <ActivityList
        items={shown}
        loading={history.isPending}
        emptyText={filter === 'ALL' ? 'No transactions yet.' : 'Nothing here among the loaded transactions.'}
      />
      {history.hasNextPage && (
        <Button block size="large" style={{ marginTop: 12 }} loading={history.isFetchingNextPage} onClick={() => history.fetchNextPage()}>
          Load more
        </Button>
      )}
    </>
  )
}
