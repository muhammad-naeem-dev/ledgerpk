import { createBrowserRouter, Navigate } from 'react-router'
import { AdminPage } from '../features/admin/AdminPage'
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
  {
    element: <RequireAuth />,
    children: [
      {
        element: <AppLayout />,
        children: [
          { index: true, element: <HomePage /> },
          { path: 'send', element: <SendMoneyPage /> },
          { path: 'passbook', element: <PassbookPage /> },
          { path: 'admin', element: <AdminPage /> },
        ],
      },
    ],
  },
  { path: '*', element: <Navigate to="/" replace /> },
])
