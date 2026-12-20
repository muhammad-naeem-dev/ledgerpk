import { createBrowserRouter } from 'react-router'
import { AccountPage } from '../features/account/AccountPage'
import { SecurityPage } from '../features/account/SecurityPage'
import { AdminPage } from '../features/admin/AdminPage'
import { ForgotPasswordPage } from '../features/auth/ForgotPasswordPage'
import { LoginPage } from '../features/auth/LoginPage'
import { RequireAuth } from '../features/auth/RequireAuth'
import { SignupPage } from '../features/auth/SignupPage'
import { NotificationsPage } from '../features/notifications/NotificationsPage'
import { SendMoneyPage } from '../features/transfer/SendMoneyPage'
import { HomePage } from '../features/wallet/HomePage'
import { PassbookPage } from '../features/wallet/PassbookPage'
import { AppLayout } from '../shared/AppLayout'
import { NotFoundPage, RouteError } from '../shared/StatePages'

export const router = createBrowserRouter([
  { path: '/login', element: <LoginPage />, errorElement: <RouteError /> },
  { path: '/signup', element: <SignupPage />, errorElement: <RouteError /> },
  { path: '/forgot-password', element: <ForgotPasswordPage />, errorElement: <RouteError /> },
  {
    element: <RequireAuth />,
    errorElement: <RouteError />,
    children: [
      {
        element: <AppLayout />,
        children: [
          { index: true, element: <HomePage /> },
          { path: 'send', element: <SendMoneyPage /> },
          { path: 'passbook', element: <PassbookPage /> },
          { path: 'notifications', element: <NotificationsPage /> },
          { path: 'account', element: <AccountPage /> },
          { path: 'account/security', element: <SecurityPage /> },
          { path: 'admin', element: <AdminPage /> },
          { path: '*', element: <NotFoundPage /> },
        ],
      },
    ],
  },
])
