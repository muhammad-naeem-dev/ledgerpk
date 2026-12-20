import { Card, Flex, theme, Typography } from 'antd'
import type { ReactNode } from 'react'

/** The centred card used by the login and signup pages. */
export function AuthCard({ title, children }: { title: string; children: ReactNode }) {
  const { token } = theme.useToken()
  return (
    <Flex justify="center" align="center" style={{ minHeight: '100vh', padding: 24, background: token.colorBgLayout }}>
      <Card style={{ width: '100%', maxWidth: 400 }}>
        <Typography.Text strong style={{ color: token.colorPrimary }}>
          LedgerPK
        </Typography.Text>
        <Typography.Title level={3} style={{ marginTop: 8 }}>
          {title}
        </Typography.Title>
        {children}
      </Card>
    </Flex>
  )
}