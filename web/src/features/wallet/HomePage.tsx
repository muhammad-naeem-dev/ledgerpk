import { ArrowDownOutlined, ArrowUpOutlined, FileTextOutlined, LockOutlined } from '@ant-design/icons'
import { useQuery } from '@tanstack/react-query'
import { Alert } from 'antd'
import { useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { getHistory, getMe } from '../../api/ledgerpk'
import { NotificationBell } from '../../shared/NotificationBell'
import { PersonAvatar } from '../../shared/PersonAvatar'
import { recentPeople } from '../transfer/recentPeople'
import { ActivityList } from './ActivityList'
import { BalanceCard } from './BalanceCard'
import { ReceiveSheet } from './ReceiveSheet'

function greeting(): string {
  const hour = new Date().getHours()
  return hour < 12 ? 'Good morning' : hour < 17 ? 'Good afternoon' : 'Good evening'
}

export function HomePage() {
  const navigate = useNavigate()
  const me = useQuery({ queryKey: ['me'], queryFn: getMe })
  const recent = useQuery({ queryKey: ['history', 'recent'], queryFn: () => getHistory(undefined, 20) })
  const [receiving, setReceiving] = useState(false)

  const items = recent.data?.items ?? []
  const people = recentPeople(items)
  const firstName = me.data?.fullName.split(' ')[0]

  return (
    <>
      <header className="home-header">
        <div>
          <div className="muted small">{greeting()}</div>
          <h1>{firstName ?? ' '}</h1>
        </div>
        {me.data && <NotificationBell userId={me.data.userId} />}
      </header>

      <BalanceCard me={me.data} />

      {me.data?.frozen && (
        <Alert
          type="warning"
          showIcon
          style={{ marginTop: 12 }}
          title="Your wallet is frozen"
          description="Money cannot be sent or received until support unfreezes it."
        />
      )}

      <nav className="quick-actions" aria-label="Quick actions">
        <Link to="/send" className="quick-action">
          <span className="qa-icon">
            <ArrowUpOutlined />
          </span>
          Send
        </Link>
        <button type="button" className="quick-action" onClick={() => setReceiving(true)} disabled={!me.data}>
          <span className="qa-icon">
            <ArrowDownOutlined />
          </span>
          Receive
        </button>
        <Link to="/passbook" className="quick-action">
          <span className="qa-icon">
            <FileTextOutlined />
          </span>
          Passbook
        </Link>
        <Link to="/account/security" className="quick-action">
          <span className="qa-icon">
            <LockOutlined />
          </span>
          Security
        </Link>
      </nav>

      {people.length > 0 && (
        <section className="section">
          <div className="section-head">
            <h2 className="section-title">Send again</h2>
          </div>
          <div className="people">
            {people.map((person) => (
              <button
                type="button"
                className="person"
                key={person.phone}
                onClick={() => navigate('/send', { state: { recipient: person } })}
              >
                <PersonAvatar name={person.fullName} size={48} />
                <span>{person.fullName.split(' ')[0]}</span>
              </button>
            ))}
          </div>
        </section>
      )}

      <section className="section">
        <div className="section-head">
          <h2 className="section-title">Recent activity</h2>
          <Link to="/passbook">See all</Link>
        </div>
        <ActivityList
          items={items.slice(0, 5)}
          loading={recent.isPending}
          emptyText="Nothing yet. Money you send or receive will show up here."
        />
      </section>

      {receiving && me.data && <ReceiveSheet me={me.data} onClose={() => setReceiving(false)} />}
    </>
  )
}
