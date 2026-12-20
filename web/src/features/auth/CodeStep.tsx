import { useMutation } from '@tanstack/react-query'
import { Button, Flex, Form, Input, Typography } from 'antd'
import { useEffect, useState } from 'react'
import { errorMessage } from '../../api/client'
import { resendCode } from '../../api/ledgerpk'
import type { LoginResponse, OtpSent } from '../../api/types'

/** The 6-box code input, as a form field named "code". onComplete runs when all 6 digits are in. */
export function CodeField({ onComplete }: { onComplete?: () => void }) {
  return (
    <Form.Item
      label="Code"
      name="code"
      rules={[{ required: true, len: 6, message: 'Enter the 6-digit code' }]}
      extra={import.meta.env.DEV ? 'Demo: no real SMS is sent. Find the code in the backend log after [FAKE SMS].' : undefined}
    >
      <Input.OTP length={6} formatter={(text) => text.replace(/\D/g, '')} onChange={() => onComplete?.()} />
    </Form.Item>
  )
}

function useNow() {
  const [now, setNow] = useState(() => Date.now())
  useEffect(() => {
    const timer = window.setInterval(() => setNow(Date.now()), 1000)
    return () => window.clearInterval(timer)
  }, [])
  return now
}

/** "Send a new code", with a countdown: the server allows one new code a minute. */
export function ResendCodeButton({ sent }: { sent: OtpSent }) {
  const [readyAt, setReadyAt] = useState(() => Date.now() + sent.resendInSeconds * 1000)
  const now = useNow()
  const mutation = useMutation({
    mutationFn: () => resendCode(sent.challengeId),
    onSuccess: (next) => setReadyAt(Date.now() + next.resendInSeconds * 1000),
  })
  const secondsLeft = Math.max(0, Math.ceil((readyAt - now) / 1000))

  return (
    <Flex vertical align="end">
      <Button
        type="link"
        disabled={secondsLeft > 0}
        loading={mutation.isPending}
        onClick={() => mutation.mutate()}
        style={{ paddingInline: 0 }}
      >
        {secondsLeft > 0 ? `Send a new code in ${secondsLeft}s` : 'Send a new code'}
      </Button>
      {mutation.isSuccess && <Typography.Text type="success">A new code was sent.</Typography.Text>}
      {mutation.isError && <Typography.Text type="danger">{errorMessage(mutation.error)}</Typography.Text>}
    </Flex>
  )
}

type CodeStepProps = {
  sent: OtpSent
  verify: (code: string) => Promise<LoginResponse>
  onVerified: (result: LoginResponse) => void
  onBack: () => void
}

/** Step 2 of login and signup: type the code that came by SMS. */
export function CodeStep({ sent, verify, onVerified, onBack }: CodeStepProps) {
  const [form] = Form.useForm<{ code: string }>()
  const mutation = useMutation({
    mutationFn: (values: { code: string }) => verify(values.code),
    onSuccess: onVerified,
  })

  return (
    <>
      <Typography.Paragraph>
        We sent a 6-digit code to <Typography.Text strong>{sent.sentTo}</Typography.Text>. It works for{' '}
        {Math.round(sent.expiresInSeconds / 60)} minutes.
      </Typography.Paragraph>
      <Form<{ code: string }> form={form} layout="vertical" size="large" requiredMark={false} onFinish={(values) => mutation.mutate(values)}>
        <CodeField onComplete={() => form.submit()} />
        {mutation.isError && (
          <Typography.Paragraph type="danger">{errorMessage(mutation.error)}</Typography.Paragraph>
        )}
        <Button type="primary" htmlType="submit" block loading={mutation.isPending}>
          Verify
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
