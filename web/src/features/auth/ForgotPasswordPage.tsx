import { useMutation } from '@tanstack/react-query'
import { Button, Flex, Form, Input, Typography } from 'antd'
import { useState } from 'react'
import { Link } from 'react-router'
import { errorMessage } from '../../api/client'
import { forgotPassword, resetPassword } from '../../api/ledgerpk'
import type { OtpSent } from '../../api/types'
import { normalizePhone, phoneRules } from '../../shared/phone'
import { AuthCard } from './AuthCard'
import { CodeField, ResendCodeButton } from './CodeStep'
import { confirmPasswordRules, newPasswordRules, passwordHint } from './passwordRules'

type ResetForm = { code: string; password: string; confirm: string }

/** Forgot password: the phone number, then the SMS code with a new password. */
export function ForgotPasswordPage() {
  const [sent, setSent] = useState<OtpSent | null>(null)
  const [done, setDone] = useState(false)

  const request = useMutation({
    mutationFn: (values: { phone: string }) => forgotPassword(normalizePhone(values.phone)),
    onSuccess: (result) => setSent(result),
  })

  if (done) {
    return (
      <AuthCard title="Password changed">
        <Typography.Paragraph>You can now log in with your new password.</Typography.Paragraph>
        <Link to="/login">
          <Button type="primary" block>
            Log in
          </Button>
        </Link>
      </AuthCard>
    )
  }

  if (sent) {
    return (
      <AuthCard title="Choose a new password">
        <ResetStep sent={sent} onDone={() => setDone(true)} onBack={() => setSent(null)} />
      </AuthCard>
    )
  }

  return (
    <AuthCard title="Forgot your password?">
      <Typography.Paragraph type="secondary">We will send a code to your mobile number.</Typography.Paragraph>
      <Form<{ phone: string }> layout="vertical" size="large" requiredMark={false} onFinish={(values) => request.mutate(values)}>
        <Form.Item label="Mobile number" name="phone" rules={phoneRules}>
          <Input placeholder="0300 1234567" inputMode="tel" autoComplete="tel" />
        </Form.Item>
        {request.isError && <Typography.Paragraph type="danger">{errorMessage(request.error)}</Typography.Paragraph>}
        <Button type="primary" htmlType="submit" block loading={request.isPending}>
          Send code
        </Button>
      </Form>
      <Typography.Paragraph type="secondary" style={{ marginTop: 16, marginBottom: 0 }}>
        Remembered it? <Link to="/login">Log in</Link>
      </Typography.Paragraph>
    </AuthCard>
  )
}

function ResetStep({ sent, onDone, onBack }: { sent: OtpSent; onDone: () => void; onBack: () => void }) {
  const mutation = useMutation({
    mutationFn: (values: ResetForm) =>
      resetPassword({ challengeId: sent.challengeId, code: values.code, newPassword: values.password }),
    onSuccess: onDone,
  })

  return (
    <>
      <Typography.Paragraph>
        If <Typography.Text strong>{sent.sentTo}</Typography.Text> has an account, we sent it a 6-digit code.
      </Typography.Paragraph>
      <Form<ResetForm> layout="vertical" size="large" requiredMark={false} onFinish={(values) => mutation.mutate(values)}>
        <CodeField />
        <Form.Item label="New password" name="password" rules={newPasswordRules} extra={passwordHint}>
          <Input.Password autoComplete="new-password" />
        </Form.Item>
        <Form.Item label="Confirm new password" name="confirm" dependencies={['password']} rules={confirmPasswordRules}>
          <Input.Password autoComplete="new-password" />
        </Form.Item>
        {mutation.isError && <Typography.Paragraph type="danger">{errorMessage(mutation.error)}</Typography.Paragraph>}
        <Button type="primary" htmlType="submit" block loading={mutation.isPending}>
          Change password
        </Button>
      </Form>
      <Flex justify="space-between" align="start" style={{ marginTop: 8 }}>
        <Button type="link" onClick={onBack} style={{ paddingInline: 0 }}>
          Back
        </Button>
        <ResendCodeButton sent={sent} />
      </Flex>
    </>
  )
}
