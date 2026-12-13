import { useState, useEffect, useCallback, useRef } from 'react'
import { createRoot } from 'react-dom/client'
import {
  LayoutDashboard,
  Ticket,
  CalendarDays,
  ChevronRight,
  LogOut,
  Plus,
  ArrowUpRight,
  Clock3,
  Users,
  ListChecks,
  RefreshCw,
  Search,
} from 'lucide-react'
import Auth from './Auth'
import { CreateClass, Details } from './Dialogs'
import { Art, Brand, Tile } from './Visuals'
import { api, day, time, initials, phase } from './api'
import './styles.css'
function App() {
  const [user, setUser] = useState(undefined),
    [notice, setNotice] = useState('')
  useEffect(() => {
    api('/auth/me')
      .then(setUser)
      .catch((e) => {
        if (e.status !== 401) setNotice(e.message)
        setUser(null)
      })
    const expired = () => {
      setNotice('Your session expired. Please sign in again.')
      setUser(null)
    }
    window.addEventListener('session-ended', expired)
    return () => window.removeEventListener('session-ended', expired)
  }, [])
  if (user === undefined)
    return (
      <main className="loading">
        <Brand />
        <p>Opening workspace…</p>
      </main>
    )
  return user ? (
    <Studio key={user.id} user={user} logout={() => setUser(null)} />
  ) : (
    <Auth
      notice={notice}
      onLogin={(u) => {
        setNotice('')
        setUser(u)
      }}
    />
  )
}
function Studio({ user, logout }) {
  const tutor = user.role === 'TUTOR'
  const [classes, setClasses] = useState([]),
    [view, setView] = useState('Studio'),
    [filter, setFilter] = useState('Upcoming'),
    [query, setQuery] = useState(''),
    [dialog, setDialog] = useState(null),
    [error, setError] = useState(''),
    [loading, setLoading] = useState(true)
  const generation = useRef(0)
  const refresh = useCallback(async () => {
    const n = ++generation.current
    try {
      const rows = await api('/classes')
      if (n === generation.current) {
        setClasses(rows)
        setError('')
      }
    } catch (e) {
      if (n === generation.current) setError(e.message)
      throw e
    } finally {
      if (n === generation.current) setLoading(false)
    }
  }, [])
  useEffect(() => {
    refresh().catch(() => {})
  }, [refresh])
  const upcoming = classes.filter((c) => c.phase === 'UPCOMING'),
    mine = classes.filter((c) => c.mine),
    feature = upcoming[0]
  const nav = [
    ['Studio', LayoutDashboard],
    tutor ? ['My classes', CalendarDays] : ['My bookings', Ticket],
  ]
  const visible = (view === 'My bookings' ? mine : classes).filter(
    (c) =>
      (filter === 'All' || phase(c.phase) === filter) &&
      (c.title + ' ' + c.topic + ' ' + c.tutor)
        .toLowerCase()
        .includes(query.toLowerCase()),
  )
  if (filter === 'Completed') visible.reverse()
  const focused = classes.find((c) => c.id === dialog)
  const stats = tutor
    ? [
        [CalendarDays, 'Upcoming classes', upcoming.length],
        [
          Users,
          'Upcoming bookings',
          upcoming.reduce((s, c) => s + c.booked, 0),
        ],
        [
          ListChecks,
          'Completed classes',
          classes.filter((c) => c.phase === 'COMPLETED').length,
        ],
      ]
    : [
        [
          CalendarDays,
          'Available classes',
          upcoming.filter((c) => !c.mine && c.booked < c.capacity).length,
        ],
        [
          Ticket,
          'Upcoming bookings',
          mine.filter((c) => c.phase === 'UPCOMING').length,
        ],
        [
          ListChecks,
          'Practice complete',
          mine.filter((c) => c.mine.completedAt).length,
        ],
      ]
  return (
    <div className="shell">
      <aside className="side">
        <Brand />
        <div className="nav-label">Workspace</div>
        <nav>
          {nav.map(([n, Icon]) => (
            <button
              key={n}
              className={view === n ? 'active' : ''}
              onClick={() => {
                setView(n)
                setFilter(n === 'Studio' ? 'Upcoming' : 'All')
                setQuery('')
              }}
            >
              <Icon size={17} />
              {n}
            </button>
          ))}
        </nav>
        <div className="identity">
          <span className="avatar">{initials(user.name)}</span>
          <div>
            <b>{user.name}</b>
            <small>{tutor ? 'Tutor' : 'Student'} account</small>
          </div>
          <button
            aria-label="Sign out"
            className="icon"
            onClick={() =>
              api('/auth/logout', 'POST')
                .then(logout)
                .catch((e) => setError(e.message))
            }
          >
            <LogOut size={16} />
          </button>
        </div>
      </aside>
      <div className="content">
        <header className="topbar">
          Workspace <ChevronRight size={14} />
          <b>{view}</b>
          <span>
            <CalendarDays size={14} />
            {day(new Date())}
          </span>
        </header>
        <main className="main">
          <div className="title-row">
            <div>
              <div className="kicker">
                <i />
                {tutor ? 'Tutor workspace' : 'Student workspace'}
              </div>
              <h1>
                {view === 'Studio' ? 'Class studio' : view}
                <em>.</em>
              </h1>
              <p className="muted">
                {view === 'My bookings'
                  ? 'Your reserved seats, attendance and practice assignments.'
                  : tutor
                    ? 'Plan your classes, manage seats and follow up with students.'
                    : 'Explore small-group classes and reserve your next seat.'}
              </p>
            </div>
            {tutor && (
              <button className="btn primary" onClick={() => setDialog('new')}>
                <Plus size={17} />
                Create class
              </button>
            )}
          </div>
          {error && (
            <p className="error" role="alert">
              {error}{' '}
              <button onClick={() => refresh().catch(() => {})}>
                Try again
              </button>
            </p>
          )}
          {view === 'Studio' && (
            <div className="overview">
              <article className="featured">
                {feature ? (
                  <>
                    <div className="feature-copy">
                      <div className="kicker">
                        <i /> Next class
                      </div>
                      <h2>{feature.title}</h2>
                      <div className="meta">
                        <span>
                          <CalendarDays />
                          {day(feature.startsAt)}
                        </span>
                        <span>
                          <Clock3 />
                          {time(feature.startsAt)}
                        </span>
                      </div>
                      <button
                        className="btn lime"
                        onClick={() => setDialog(feature.id)}
                      >
                        {tutor ? 'View roster' : 'View class'}
                        <ArrowUpRight size={15} />
                      </button>
                    </div>
                    <Art topic={feature.topic} />
                  </>
                ) : (
                  <h2>
                    {loading ? 'Loading schedule…' : 'No upcoming classes'}
                  </h2>
                )}
              </article>
              <section className="snapshot">
                <h3>At a glance</h3>
                {stats.map(([Icon, n, x]) => (
                  <div key={n}>
                    <Icon size={17} />
                    <span>{n}</span>
                    <b>{loading ? '–' : x}</b>
                  </div>
                ))}
              </section>
            </div>
          )}
          <section>
            <div className="section-title">
              <h2>
                {view === 'Studio'
                  ? 'Class schedule'
                  : tutor
                    ? 'Published classes'
                    : 'Booked classes'}
              </h2>
              <button
                className="icon"
                aria-label="Refresh classes"
                onClick={() => refresh().catch(() => {})}
              >
                <RefreshCw size={16} />
              </button>
            </div>
            <div className="tools">
              <div className="tabs">
                {['Upcoming', 'Completed', 'All'].map((s) => (
                  <button
                    key={s}
                    aria-pressed={filter === s}
                    onClick={() => setFilter(s)}
                  >
                    {s}
                  </button>
                ))}
              </div>
              <label className="search">
                <Search size={15} />
                <input
                  aria-label="Search classes"
                  placeholder="Search classes"
                  value={query}
                  onChange={(e) => setQuery(e.target.value)}
                />
              </label>
            </div>
            <div className="list">
              {visible.map((c) => {
                const left = c.capacity - c.booked
                return (
                  <button
                    key={c.id}
                    className="class-row"
                    aria-label={'Open ' + c.title}
                    onClick={() => setDialog(c.id)}
                  >
                    <Tile topic={c.topic} />
                    <div>
                      <strong>{c.title}</strong>
                      <small>
                        {c.topic} · {c.durationMinutes} min
                      </small>
                    </div>
                    <div className="when">
                      <b>{day(c.startsAt)}</b>
                      <small>{time(c.startsAt)}</small>
                    </div>
                    <div className="seats">
                      <span className={'pill ' + (left <= 1 ? 'amber' : '')}>
                        {c.phase !== 'UPCOMING'
                          ? phase(c.phase)
                          : c.mine
                            ? 'Booked'
                            : !left
                              ? 'Class full'
                              : left +
                                (left === 1 ? ' seat left' : ' seats left')}
                      </span>
                      <small>
                        {c.booked}/{c.capacity} booked
                      </small>
                    </div>
                    <ChevronRight size={17} />
                  </button>
                )
              })}
              {!visible.length && (
                <div className="empty">
                  {loading ? 'Loading schedule…' : 'No matching classes'}
                </div>
              )}
            </div>
          </section>
        </main>
      </div>
      {dialog === 'new' && (
        <CreateClass
          close={() => setDialog(null)}
          created={async () => {
            await refresh()
            setDialog(null)
            setFilter('Upcoming')
            setQuery('')
          }}
        />
      )}
      {focused && (
        <Details
          key={focused.id}
          lesson={focused}
          tutor={tutor}
          close={() => setDialog(null)}
          refresh={refresh}
        />
      )}
    </div>
  )
}
createRoot(document.getElementById('root')).render(<App />)
