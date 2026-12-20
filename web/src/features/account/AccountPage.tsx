import { BellOutlined, LockOutlined, LogoutOutlined, RightOutlined, SafetyOutlined } from '@ant-design/icons'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { Button, Tag } from 'antd'
import type { ReactNode } from 'react'
import { Link, useNavigate } from 'react-router'
import { getMe } from '../../api/ledgerpk'
import { PageHeader } from '../../shared/PageHeader'
import { PersonAvatar } from '../../shared/PersonAvatar'
import { formatPhone } from '../../shared/phone'
import { clearSession } from '../auth/session'

function MenuRow({ to, icon, title, subtitle }: { to: string; icon: ReactNode; title: string; subtitle: string }) {
  return (
    <Link to={to} className="row">
      <span className="row-icon">{icon}</span>
      <span className="row-main">
        <span className="row-title">{title}</span>
        <span className="row-sub">{subtitle}</span>
      </span>
      <RightOutlined className="muted" />
    </Link>
  )
}

export function AccountPage() {
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const me = useQuery({ queryKey: ['me'], queryFn: getMe })

  function logOut() {
    clearSession()
    queryClient.clear()
    navigate('/login', { replace: true })
  }

  return (
    <>
      <PageHeader title="Account" />
      <section className="card profile" aria-label="Profile">
        {me.data ? (
          <>
            <PersonAvatar name={me.data.fullName} size={56} />
            <div style={{ flex: 1, minWidth: 0 }}>
              <div className="profile-name">{me.data.fullName}</div>
              <div className="muted">{formatPhone(me.data.phone)}</div>
            </div>
            {me.data.role === 'ADMIN' && <Tag color="cyan">Admin</Tag>}
          </>
        ) : (
          <span className="skeleton" style={{ width: '60%', height: 20 }} />
        )}
      </section>

      <div className="card list section">
        <MenuRow to="/account/security" icon={<LockOutlined />} title="Security" subtitle="Change your password" />
        <MenuRow to="/notifications" icon={<BellOutlined />} title="Notifications" subtitle="Money in and account updates" />
        {me.data?.role === 'ADMIN' && (
          <MenuRow to="/admin" icon={<SafetyOutlined />} title="Admin panel" subtitle="Users, top-ups, freezes and reversals" />
        )}
      </div>

      <Button danger size="large" block icon={<LogoutOutlined />} onClick={logOut} className="section">
        Log out
      </Button>
      <p className="muted small center" style={{ marginTop: 24 }}>
        LedgerPK uses mock money. No real payments are made.
      </p>
    </>
  )
}
