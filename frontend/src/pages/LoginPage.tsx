import { ArrowRight, BadgeCheck, Building2, ShieldCheck, Sparkles } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { Navigate, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/useAuth'

export function LoginPage() {
  const { session, login } = useAuth()
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [pending, setPending] = useState(false)

  if (session) return <Navigate to="/" replace />

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setPending(true)
    setError('')
    try {
      await login(email.trim(), password)
      navigate('/', { replace: true })
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'Unable to sign in. Please try again.')
    } finally {
      setPending(false)
    }
  }

  return (
    <main className="login-layout">
      <section className="login-story">
        <div className="login-brand"><span className="brand-mark">N</span><span>nexushr</span></div>
        <div className="story-content">
          <span className="story-kicker"><Sparkles size={14} /> A better day at work starts here</span>
          <h1>People first.<br /><span>Progress always.</span></h1>
          <p>One thoughtful workspace for the people who make your organization thrive.</p>
          <div className="story-points">
            <div><BadgeCheck size={18} /><span>Everything your team needs, in one place</span></div>
            <div><ShieldCheck size={18} /><span>Secure access that respects your role</span></div>
            <div><Building2 size={18} /><span>Built for every stage of your people journey</span></div>
          </div>
        </div>
        <p className="story-footer">NexusHR <span>·</span> People Operations Platform</p>
      </section>
      <section className="login-side">
        <div className="login-form-wrap">
          <p className="eyebrow">WELCOME BACK</p>
          <h2>Sign in to your workspace</h2>
          <p className="login-subtitle">Enter your work credentials to continue.</p>
          <form onSubmit={submit} className="mt-8 space-y-5">
            <label className="block">
              <span className="field-label">Work email</span>
              <input
                type="email"
                autoComplete="username"
                required
                value={email}
                onChange={(event) => setEmail(event.target.value)}
                placeholder="you@company.com"
                className="field-input"
              />
            </label>
            <label className="block">
              <span className="field-label">Password</span>
              <input
                type="password"
                autoComplete="current-password"
                required
                value={password}
                onChange={(event) => setPassword(event.target.value)}
                placeholder="Enter your password"
                className="field-input"
              />
            </label>
            {error && <div role="alert" className="rounded-lg bg-rose-50 px-3 py-2 text-sm text-rose-700">{error}</div>}
            <button type="submit" className="button-primary mt-2 w-full" disabled={pending}>
              {pending ? 'Signing in…' : 'Sign in'} {!pending && <ArrowRight size={17} />}
            </button>
          </form>
          <p className="mt-7 text-center text-xs leading-5 text-slate-400">
            Access is managed by your organization. If you need help, reach out to your HR administrator.
          </p>
        </div>
        <div className="login-bottom">© {new Date().getFullYear()} NexusHR <span>·</span> Secure people operations</div>
      </section>
    </main>
  )
}
