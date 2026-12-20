import { Navigate, Outlet, useLocation } from 'react-router'
import { getToken } from './session'

/** Sends anyone without a valid token to the login page, and back here after logging in. */
export function RequireAuth() {
  const location = useLocation()
  if (!getToken()) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />
  }
  return <Outlet />
}