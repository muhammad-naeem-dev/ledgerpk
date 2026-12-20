import { Button } from 'antd'
import { isRouteErrorResponse, Link, useRouteError } from 'react-router'

export function NotFoundPage() {
  return (
    <div className="state">
      <div className="state-code">404</div>
      <h1 style={{ fontSize: 20 }}>Page not found</h1>
      <p className="muted" style={{ margin: '0 0 12px' }}>
        This page does not exist or has moved.
      </p>
      <Link to="/">
        <Button type="primary" size="large">
          Go home
        </Button>
      </Link>
    </div>
  )
}

/** Shown instead of a blank screen when a page crashes. */
export function RouteError() {
  const error = useRouteError()
  if (isRouteErrorResponse(error) && error.status === 404) {
    return <NotFoundPage />
  }
  console.error(error)
  return (
    <div className="state">
      <div className="state-code">Oops</div>
      <h1 style={{ fontSize: 20 }}>Something went wrong</h1>
      <p className="muted" style={{ margin: '0 0 12px' }}>
        Your money is safe. Reload the page to try again.
      </p>
      <Button type="primary" size="large" onClick={() => window.location.reload()}>
        Reload
      </Button>
      <a href="/">Go home</a>
    </div>
  )
}
