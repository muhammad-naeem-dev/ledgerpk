import { useMutation } from '@tanstack/react-query'
import { Button, Form, Input, Typography } from 'antd'
import { Link, useNavigate } from 'react-router'
import { errorMessage } from '../../api/client'
import { login, signup } from '../../api/ledgerpk'
import { normalizePhone, phoneRules } from '../../shared/phone'
import { AuthCard } from './AuthCard'
import { saveSession } from './session'

type SignupForm = { phone: string; fullName: string; password: string; confirm: string }

export function SignupPage() {
  const navigate = useNavigate()

  const mutation = useMutation({
    mutationFn: async (values: SignupForm) => {
      const phone = normalizePhone(values.phone)
      await signup({ phone, fullName: values.fullName.trim(), password: values.password })
      return login({ phone, password: values.password })   // log straight in after signing up
    },
    onSuccess: (result) => {
      saveSession(result.accessToken, result.expiresIn)
      navigate('/', { replace: true })
    },
  })

  return (
    <AuthCard title="Create your account">
      <Form<SignupForm> layout="vertical" requiredMark={false} onFinish={(values) => mutation.mutate(values)}>
        <Form.Item label="Full name" name="fullName" rules={[{ required: true, whitespace: true, message: 'Enter your name' }, { max: 100 }]}>
          <Input autoComplete="name" />
        </Form.Item>
        <Form.Item label="Mobile number" name="phone" rules={phoneRules}>
          <Input placeholder="0300 1234567" inputMode="tel" autoComplete="tel" />
        </Form.Item>
        <Form.Item
          label="Password"
          name="password"
          rules={[{ required: true, message: 'Choose a password' }, { min: 8, max: 72, message: 'Use 8 to 72 characters' }]}
        >
          <Input.Password autoComplete="new-password" />
        </Form.Item>
        <Form.Item
          label="Confirm password"
          name="confirm"
          dependencies={['password']}
          rules={[
            { required: true, message: 'Type the password again' },
            ({ getFieldValue }) => ({
              validator: (_rule, value) =>
                !value || getFieldValue('password') === value
                  ? Promise.resolve()
                  : Promise.reject(new Error('The two passwords do not match')),
            }),
          ]}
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