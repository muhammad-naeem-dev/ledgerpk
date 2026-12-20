import { createBrowserRouter, Navigate } from 'react-router'
import { SecurityPage } from '../features/account/SecurityPage'
import { AdminPage } from '../features/admin/AdminPage'
import { ForgotPasswordPage } from '../features/auth/ForgotPasswordPage'
import { LoginPage } from '../features/auth/LoginPage'
import { RequireAuth } from '../features/auth/RequireAuth'
import { SignupPage } from '../features/auth/SignupPage'
import { SendMoneyPage } from '../features/transfer/SendMoneyPage'
import { HomePage } from '../features/wallet/HomePage'
import { PassbookPage } from '../features/wallet/PassbookPage'
import { AppLayout } from '../shared/AppLayout'

export const router = createBrowserRouter([
  { path: '/login', element: <LoginPage /> },
  { path: '/signup', element: <SignupPage /> },
  { path: '/forgot-password', element: <ForgotPasswordPage /> },
  {
    element: <RequireAuth />,
    children: [
      {
        element: <AppLayout />,
        children: [
          { index: true, element: <HomePage /> },
          { path: 'send', element: <SendMoneyPage /> },
          { path: 'passbook', element: <PassbookPage /> },
          { path: 'security', element: <SecurityPage /> },
          { path: 'admin', element: <AdminPage /> },
        ],
      },
    ],
  },
  { path: '*', element: <Navigate to="/" replace /> },
])
