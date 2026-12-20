import { useInfiniteQuery } from '@tanstack/react-query'
import { Button, Card, Flex, Typography } from 'antd'
import { errorMessage } from '../../api/client'
import { getHistory } from '../../api/ledgerpk'
import { HistoryTable } from './HistoryTable'

/** Every entry of the wallet, newest first, 20 at a time with the API's cursor. */
export function PassbookPage() {
  const history = useInfiniteQuery({
    queryKey: ['history', 'all'],
    queryFn: ({ pageParam }) => getHistory(pageParam, 20),
    initialPageParam: undefined as number | undefined,
    getNextPageParam: (lastPage) => lastPage.nextCursor ?? undefined,
  })

  const items = history.data?.pages.flatMap((page) => page.items)

  return (
    <Card title="Passbook">
      {history.isError ? (
        <Typography.Text type="danger">{errorMessage(history.error)}</Typography.Text>
      ) : (
        <Flex vertical gap={16}>
          <HistoryTable items={items} loading={history.isPending} />
          {history.hasNextPage && (
            <Flex justify="center">
              <Button onClick={() => history.fetchNextPage()} loading={history.isFetchingNextPage}>
                Load more
              </Button>
            </Flex>
          )}
          {history.isSuccess && !history.hasNextPage && items && items.length > 0 && (
            <Typography.Text type="secondary" style={{ textAlign: 'center' }}>
              That is everything since your wallet was opened.
            </Typography.Text>
          )}
        </Flex>
      )}
    </Card>
  )
}
