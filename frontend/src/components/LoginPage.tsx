import { useState, type FormEvent } from 'react'
import { Wrench } from 'lucide-react'

export function LoginPage({
  busy,
  canRetry,
  error,
  onLogin,
  onRetry,
}: {
  busy: boolean
  canRetry: boolean
  error?: string
  onLogin: (username: string, password: string) => void
  onRetry: () => void
}) {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')

  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    onLogin(username, password)
  }

  return (
    <main className="auth-screen">
      <section aria-labelledby="login-title" className="auth-card">
        <div className="auth-brand">
          <span className="brand-mark"><Wrench size={20} strokeWidth={2.4} /></span>
          <span className="brand-copy"><strong>pitlane</strong><small>SHOP MANAGER</small></span>
        </div>
        <span className="eyebrow">STAFF WORKSPACE</span>
        <h1 id="login-title">Welcome back.</h1>
        <p>Sign in with your workshop account to continue.</p>
        {error && <div className="inline-error" role="alert">{error}</div>}
        <form className="stacked-form" onSubmit={submit}>
          <label>
            Username
            <input
              autoComplete="username"
              autoFocus
              onChange={(event) => setUsername(event.target.value)}
              required
              value={username}
            />
          </label>
          <label>
            Password
            <input
              autoComplete="current-password"
              onChange={(event) => setPassword(event.target.value)}
              required
              type="password"
              value={password}
            />
          </label>
          <button className="button button-primary auth-submit" disabled={busy} type="submit">
            {busy ? 'Signing in…' : 'Sign in'}
          </button>
        </form>
        {canRetry && (
          <button className="auth-retry" onClick={onRetry} type="button">
            Retry connection
          </button>
        )}
      </section>
    </main>
  )
}
