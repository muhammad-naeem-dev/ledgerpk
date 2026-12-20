import type { FormRule } from 'antd'

export const passwordHint = 'At least 8 characters. A short phrase is easy to remember and hard to guess.'

export const newPasswordRules: FormRule[] = [
  { required: true, message: 'Choose a password' },
  { min: 8, max: 72, message: 'Use 8 to 72 characters' },
]

/** For a "confirm password" field: it must match the field named "password". */
export const confirmPasswordRules: FormRule[] = [
  { required: true, message: 'Type the password again' },
  ({ getFieldValue }) => ({
    validator: (_rule, value) =>
      !value || getFieldValue('password') === value
        ? Promise.resolve()
        : Promise.reject(new Error('The two passwords do not match')),
  }),
]
