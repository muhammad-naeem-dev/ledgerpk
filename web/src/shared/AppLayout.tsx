import { FileTextOutlined, HomeOutlined, LogoutOutlined, SafetyOutlined, SendOutlined, UserOutlined } from '@ant-design/icons'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { Button, Typography } from 'antd'
import type { ReactNode } from 'react'
import { Link, NavLink, Outlet, useLocation, useNavigate } from 'react-router'
import { getMe } from '../api/ledgerpk'
import { clearSession } from '../features/auth/session'
import { LogoMark } from './Logo'
import { formatPhone } from './phone'

type Tab = { to: string; label: string; icon: ReactNode }

// Four destinations: a navigation bar holds three to five (Material 3). Admin is reached from Account.
const tabs: Tab[] = [
  { to: '/', label: 'Home', icon: <HomeOutlined /> },
  { to: '/send', label: 'Send', icon: <SendOutlined /> },
  { to: '/passbook', label: 'Passbook', icon: <FileTextOutlined /> },
  { to: '/account', label: 'Account', icon: <UserOutlined /> },
]

/** The frame around every page after login: a bottom bar on a phone, a side rail on a wider screen. */
export function AppLayout() {
  const location = useLocation()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const me = useQuery({ queryKey: ['me'], queryFn: getMe })
  const wide = location.pathname.startsWith('/admin')

  function logOut() {
    clearSession()
    queryClient.clear()
    navigate('/login', { replace: true })
  }

  return (
    <div className="shell">
      <aside className="rail">
        <Link to="/" className="rail-brand">
          <LogoMark size={30} />
          LedgerPK
        </Link>
        <nav aria-label="Main">
          {tabs.map((tab) => (
            <NavLink key={tab.to} to={tab.to} end={tab.to === '/'} className="rail-item">
              {tab.icon}
              {tab.label}
            </NavLink>
          ))}
          {me.data?.role === 'ADMIN' && (
            <NavLink to="/admin" className="rail-item">
              <SafetyOutlined />
              Admin
            </NavLink>
          )}
        </nav>
        {me.data && (
          <div className="rail-user">
            <Typography.Text strong ellipsis style={{ display: 'block' }}>
              {me.data.fullName}
            </Typography.Text>
            <div className="muted small">{formatPhone(me.data.phone)}</div>
            <Button type="text" icon={<LogoutOutlined />} onClick={logOut} style={{ marginTop: 8, paddingInline: 8 }}>
              Log out
            </Button>
          </div>
        )}
      </aside>

      <main className={wide ? 'shell-main wide' : 'shell-main'}>
        <Outlet />
      </main>

      <nav className="bottom-nav" aria-label="Main">
        {tabs.map((tab) => (
          <NavLink key={tab.to} to={tab.to} end={tab.to === '/'} className="nav-item">
            <span className="nav-icon">{tab.icon}</span>
            {tab.label}
          </NavLink>
        ))}
      </nav>
    </div>
  )
}
