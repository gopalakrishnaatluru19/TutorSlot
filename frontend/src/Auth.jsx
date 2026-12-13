import { useState } from 'react'
import { GraduationCap, UserRound, ArrowRight } from 'lucide-react'
import { Brand, Art } from './Visuals'
import { api } from './api'
export default function Auth({ onLogin, notice }) {
  const [register, setRegister] = useState(false),
    [busy, setBusy] = useState(false),
    [error, setError] = useState(notice)
  async function enter(data, signup) {
    setBusy(true)
    setError('')
    try {
      onLogin(
        await api('/auth/' + (signup ? 'register' : 'login'), 'POST', data),
      )
    } catch (e) {
      setError(e.message)
    } finally {
      setBusy(false)
    }
  }
  return (
    <main className="login">
      <section className="cover">
        <Brand />
        <div className="cover-copy">
          <div className="kicker">Small-group learning</div>
          <h1>
            The class
            <br />
            studio<span>.</span>
          </h1>
          <p>Book a seat, learn together and keep track of what comes next.</p>
        </div>
        <Art />
        <footer>
          <GraduationCap size={17} /> Tutor booking & learning tracker
        </footer>
      </section>
      <section className="login-pane">
        <div className="login-box">
          <div className="kicker">Workspace access</div>
          <h2>{register ? 'Create your account' : 'Welcome back'}</h2>
          <p className="muted">
            {register
              ? 'Create a student profile to book classes.'
              : 'Sign in to your TutorSlot workspace.'}
          </p>
          <form
            onSubmit={(e) => {
              e.preventDefault()
              enter(Object.fromEntries(new FormData(e.currentTarget)), register)
            }}
          >
            {register && (
              <label>
                Full name
                <input
                  name="name"
                  required
                  maxLength="80"
                  autoComplete="name"
                />
              </label>
            )}
            <label>
              Email
              <input
                name="email"
                type="email"
                autoComplete="email"
                required
                maxLength="180"
                placeholder="you@example.com"
              />
            </label>
            <label>
              Password
              <input
                name="password"
                type="password"
                autoComplete={register ? 'new-password' : 'current-password'}
                required
                minLength={register ? 8 : 1}
                maxLength="72"
                placeholder={
                  register ? 'At least 8 characters' : 'Enter your password'
                }
              />
            </label>
            {error && (
              <p className="error" role="alert">
                {error}
              </p>
            )}
            <button className="btn primary" disabled={busy}>
              {register ? 'Create student account' : 'Sign in'}
              <ArrowRight size={16} />
            </button>
          </form>
          <button
            className="link"
            onClick={() => {
              setRegister(!register)
              setError('')
            }}
          >
            {register
              ? 'Already registered? Sign in'
              : 'New student? Create an account'}
          </button>
          <div className="demo-title">Demo accounts</div>
          <div className="demos">
            {[
              ['Mira Rao', 'Tutor', 'mira'],
              ['Asha Nair', 'Student A', 'asha'],
              ['Ravi Shah', 'Student B', 'ravi'],
            ].map(([name, role, login]) => (
              <button
                key={login}
                disabled={busy}
                onClick={() =>
                  enter(
                    {
                      email: login + '@tutorslot.test',
                      password: 'TutorSlot123!',
                    },
                    false,
                  )
                }
              >
                {login === 'mira' ? (
                  <GraduationCap size={18} />
                ) : (
                  <UserRound size={18} />
                )}
                <b>{name}</b>
                <small>{role}</small>
              </button>
            ))}
          </div>
        </div>
      </section>
    </main>
  )
}
