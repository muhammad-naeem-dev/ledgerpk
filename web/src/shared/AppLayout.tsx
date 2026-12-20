import { useQuery, useQueryClient } from '@tanstack/react-query'
import { Button, Flex, Layout, theme, Typography } from 'antd'
import { Outlet, useNavigate } from 'react-router'
import { getMe } from '../api/ledgerpk'
import { clearSession } from '../features/auth/session'

/** The frame around every page after login: a top bar and the page in the middle. */
export function AppLayout() {
  const { token } = theme.useToken()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const me = useQuery({ queryKey: ['me'], queryFn: getMe })

  function logOut() {
    clearSession()
    queryClient.clear()
    navigate('/login', { replace: true })
  }

  return (
    <Layout style={{ minHeight: '100vh' }}>
      <Layout.Header
        style={{
          background: token.colorBgContainer,
          borderBottom: `1px solid ${token.colorBorderSecondary}`,
          paddingInline: 24,
        }}
      >
        <Flex align="center" gap={16} style={{ height: '100%', maxWidth: 960, margin: '0 auto' }}>
          <Typography.Text strong style={{ fontSize: 18, color: token.colorPrimary }}>
            LedgerPK
          </Typography.Text>
          <div style={{ flex: 1 }} />
          {me.isSuccess && <Typography.Text type="secondary">{me.data.fullName}</Typography.Text>}
          <Button onClick={logOut}>Log out</Button>
        </Flex>
      </Layout.Header>
      <Layout.Content style={{ padding: 24, width: '100%', maxWidth: 1008, margin: '0 auto' }}>
        <Outlet />
      </Layout.Content>
    </Layout>
  )
}