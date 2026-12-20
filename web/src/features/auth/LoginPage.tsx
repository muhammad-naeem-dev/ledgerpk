import { useMutation } from '@tanstack/react-query'
import { Button, Form, Input, Typography } from 'antd'
import { Link, useLocation, useNavigate } from 'react-router'
import { errorMessage } from '../../api/client'
import { login } from '../../api/ledgerpk'
import { normalizePhone, phoneRules } from '../../shared/phone'
import { AuthCard } from './AuthCard'
import { saveSession } from './session'

type LoginForm = { phone: string; password: string }

export function LoginPage() {
  const navigate = useNavigate()
  const location = useLocation()
  const from = (location.state as { from?: string } | null)?.from ?? '/'

  const mutation = useMutation({
    mutationFn: (values: LoginForm) => login({ phone: normalizePhone(values.phone), password: values.password }),
    onSuccess: (result) => {
      saveSession(result.accessToken, result.expiresIn)
      navigate(from, { replace: true })
    },
  })

  return (
    <AuthCard title="Log in">
      <Form<LoginForm> layout="vertical" requiredMark={false} onFinish={(values) => mutation.mutate(values)}>
        <Form.Item label="Mobile number" name="phone" rules={phoneRules}>
          <Input placeholder="0300 1234567" inputMode="tel" autoComplete="tel" />
        </Form.Item>
        <Form.Item label="Password" name="password" rules={[{ required: true, message: 'Enter your password' }]}>
          <Input.Password autoComplete="current-password" />
        </Form.Item>
        {mutation.isError && (
          <Typography.Paragraph type="danger">{errorMessage(mutation.error)}</Typography.Paragraph>
        )}
        <Button type="primary" htmlType="submit" block loading={mutation.isPending}>
          Log in
        </Button>
      </Form>
      <Typography.Paragraph type="secondary" style={{ marginTop: 16, marginBottom: 0 }}>
        New to LedgerPK? <Link to="/signup">Create an account</Link>
      </Typography.Paragraph>
    </AuthCard>
  )
}