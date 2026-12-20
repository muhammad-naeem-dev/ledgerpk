import { useMutation } from '@tanstack/react-query'
import { Button, Form, Input, Typography } from 'antd'
import { errorMessage } from '../../api/client'
import { changePassword } from '../../api/ledgerpk'
import { PageHeader } from '../../shared/PageHeader'
import { confirmPasswordRules, newPasswordRules, passwordHint } from '../auth/passwordRules'

type ChangeForm = { current: string; password: string; confirm: string }

/** Account security: change the password. */
export function SecurityPage() {
  const [form] = Form.useForm<ChangeForm>()
  const mutation = useMutation({
    mutationFn: (values: ChangeForm) => changePassword({ currentPassword: values.current, newPassword: values.password }),
    onSuccess: () => form.resetFields(),
  })

  return (
    <>
      <PageHeader title="Change password" back="/account" />
      <div className="card" style={{ padding: 20 }}>
      <Form<ChangeForm> form={form} layout="vertical" size="large" requiredMark={false} onFinish={(values) => mutation.mutate(values)}>
        <Form.Item label="Current password" name="current" rules={[{ required: true, message: 'Enter your current password' }]}>
          <Input.Password autoComplete="current-password" />
        </Form.Item>
        <Form.Item label="New password" name="password" rules={newPasswordRules} extra={passwordHint}>
          <Input.Password autoComplete="new-password" />
        </Form.Item>
        <Form.Item label="Confirm new password" name="confirm" dependencies={['password']} rules={confirmPasswordRules}>
          <Input.Password autoComplete="new-password" />
        </Form.Item>
        {mutation.isError && <Typography.Paragraph type="danger">{errorMessage(mutation.error)}</Typography.Paragraph>}
        {mutation.isSuccess && <Typography.Paragraph type="success">Your password was changed.</Typography.Paragraph>}
        <Button type="primary" htmlType="submit" block loading={mutation.isPending}>
          Change password
        </Button>
      </Form>
      </div>
    </>
  )
}
