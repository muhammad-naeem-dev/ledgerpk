import { ArrowLeftOutlined } from '@ant-design/icons'
import { Button } from 'antd'
import type { ReactNode } from 'react'
import { useNavigate } from 'react-router'

type PageHeaderProps = {
  title: string
  /** A page to go back to, or a function for steps inside one page. */
  back?: string | (() => void)
  extra?: ReactNode
}

export function PageHeader({ title, back, extra }: PageHeaderProps) {
  const navigate = useNavigate()
  const goBack = typeof back === 'string' ? () => navigate(back) : back
  return (
    <header className="page-header">
      {goBack && <Button type="text" shape="circle" icon={<ArrowLeftOutlined />} aria-label="Back" onClick={goBack} />}
      <h1>{title}</h1>
      {extra}
    </header>
  )
}
