import { useMutation } from '@tanstack/react-query'
import { Button, Form, Input, Typography } from 'antd'
import { useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { errorMessage } from '../../api/client'
import { signup, verifySignup } from '../../api/ledgerpk'
import type { OtpSent } from '../../api/types'
import { normalizePhone, phoneRules } from '../../shared/phone'
import { AuthCard } from './AuthCard'
import { CodeStep } from './CodeStep'
import { confirmPasswordRules, newPasswordRules, passwordHint } from './passwordRules'
import { saveSession } from './session'

type SignupForm = { phone: string; fullName: string; password: string; confirm: string }

export function SignupPage() {
  const navigate = useNavigate()

  const [sent, setSent] = useState<OtpSent | null>(null)

  const mutation = useMutation({
    mutationFn: (values: SignupForm) =>
      signup({ phone: normalizePhone(values.phone), fullName: values.fullName.trim(), password: values.password }),
    onSuccess: (result) => setSent(result),
  })

  if (sent) {
    return (
      <AuthCard title="Verify your number">
        <CodeStep
          sent={sent}
          verify={(code) => verifySignup({ challengeId: sent.challengeId, code })}
          onVerified={(result) => {
            saveSession(result.accessToken, result.expiresIn)   // the account is ready: log straight in
            navigate('/', { replace: true })
          }}
          onBack={() => setSent(null)}
        />
      </AuthCard>
    )
  }

  return (
    <AuthCard title="Create your account">
      <Form<SignupForm> layout="vertical" size="large" requiredMark={false} onFinish={(values) => mutation.mutate(values)}>
        <Form.Item label="Full name" name="fullName" rules={[{ required: true, whitespace: true, message: 'Enter your name' }, { max: 100 }]}>
          <Input autoComplete="name" />
        </Form.Item>
        <Form.Item label="Mobile number" name="phone" rules={phoneRules}>
          <Input placeholder="0300 1234567" inputMode="tel" autoComplete="tel" />
        </Form.Item>
        <Form.Item label="Password" name="password" rules={newPasswordRules} extra={passwordHint}>
          <Input.Password autoComplete="new-password" />
        </Form.Item>
        <Form.Item
          label="Confirm password"
          name="confirm"
          dependencies={['password']}
          rules={confirmPasswordRules}
        >
          <Input.Password autoComplete="new-password" />
        </Form.Item>
        {mutation.isError && (
          <Typography.Paragraph type="danger">{errorMessage(mutation.error)}</Typography.Paragraph>
        )}
        <Button type="primary" htmlType="submit" block loading={mutation.isPending}>
          Create account
        </Button>
      </Form>
      <Typography.Paragraph type="secondary" style={{ marginTop: 16, marginBottom: 0 }}>
        Already have an account? <Link to="/login">Log in</Link>
      </Typography.Paragraph>
    </AuthCard>
  )
}