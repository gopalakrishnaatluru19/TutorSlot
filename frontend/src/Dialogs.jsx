import { useState, useEffect, useRef } from 'react'
import {
  X,
  CalendarDays,
  Clock3,
  Users,
  BookOpen,
  ClipboardCheck,
} from 'lucide-react'
import { api, day, time, phase } from './api'
import { Tile } from './Visuals'
function Dialog({ title, close, children }) {
  const ref = useRef(null)
  useEffect(() => {
    const el = ref.current
    el.showModal()
    return () => el.close()
  }, [])
  return (
    <dialog
      ref={ref}
      aria-label={title}
      onCancel={(e) => {
        e.preventDefault()
        close()
      }}
    >
      <header className="dialog-head">
        <h2>{title}</h2>
        <button className="icon" aria-label="Close dialog" onClick={close}>
          <X size={19} />
        </button>
      </header>
      {children}
    </dialog>
  )
}
export function CreateClass({ close, created }) {
  const [error, setError] = useState(''),
    [busy, setBusy] = useState(false)
  async function submit(e) {
    e.preventDefault()
    setBusy(true)
    setError('')
    const data = Object.fromEntries(new FormData(e.currentTarget))
    try {
      data.startsAt = new Date(data.startsAt).toISOString()
      data.durationMinutes = Number(data.durationMinutes)
      data.capacity = Number(data.capacity)
      await api('/classes', 'POST', data)
      await created()
    } catch (e) {
      setError(e.message)
    } finally {
      setBusy(false)
    }
  }
  return (
    <Dialog title="Publish a class" close={close}>
      <form onSubmit={submit}>
        <label>
          Class title
          <input
            name="title"
            required
            maxLength="100"
            placeholder="e.g. Java Basics"
          />
        </label>
        <label>
          Topic
          <select name="topic">
            {['Java', 'SQL', 'React', 'Algorithms', 'Other'].map((t) => (
              <option key={t}>{t}</option>
            ))}
          </select>
        </label>
        <label>
          Description
          <textarea name="description" required maxLength="800" />
        </label>
        <label>
          Starts at · local time
          <input name="startsAt" type="datetime-local" required />
        </label>
        <div className="form-grid">
          <label>
            Duration (minutes)
            <input
              name="durationMinutes"
              type="number"
              min="10"
              max="480"
              defaultValue="60"
              required
            />
          </label>
          <label>
            Seats
            <input
              name="capacity"
              type="number"
              min="1"
              max="100"
              defaultValue="5"
              required
            />
          </label>
        </div>
        {error && (
          <p role="alert" className="error">
            {error}
          </p>
        )}
        <div className="actions">
          <button className="btn" type="button" onClick={close}>
            Cancel
          </button>
          <button className="btn primary" disabled={busy}>
            Publish class
          </button>
        </div>
      </form>
    </Dialog>
  )
}
export function Details({ lesson: c, tutor, close, refresh }) {
  const [roster, setRoster] = useState(null),
    [revision, setRevision] = useState(0),
    [error, setError] = useState(''),
    [busy, setBusy] = useState(false)
  useEffect(() => {
    if (!tutor) return
    const ctrl = new AbortController()
    api('/classes/' + c.id + '/roster', 'GET', undefined, ctrl.signal)
      .then(setRoster)
      .catch((e) => {
        if (e.name !== 'AbortError') setError(e.message)
      })
    return () => ctrl.abort()
  }, [c.id, tutor, revision])
  async function act(path, method, data) {
    setError('')
    setBusy(true)
    try {
      await api('/classes/' + c.id + path, method, data)
      await refresh()
      setRevision((n) => n + 1)
    } catch (e) {
      setError(e.message)
      await refresh().catch(() => {})
    } finally {
      setBusy(false)
    }
  }
  const ended = c.phase === 'COMPLETED'
  return (
    <Dialog title={c.title} close={close}>
      <div className="detail-topic">
        <Tile topic={c.topic} />
        <div>
          <b>{c.topic}</b>
          <small>With {c.tutor}</small>
        </div>
        <span className="pill neutral">{phase(c.phase)}</span>
      </div>
      <p className="description">{c.description}</p>
      <div className="meta wrap">
        <span>
          <CalendarDays />
          {day(c.startsAt)} · {time(c.startsAt)}
        </span>
        <span>
          <Clock3 />
          {c.durationMinutes} min
        </span>
        <span>
          <Users />
          {c.booked}/{c.capacity} booked
        </span>
      </div>
      {error && (
        <p className="error" role="alert">
          {error}
        </p>
      )}
      {!tutor && (
        <section className="detail-section">
          {c.mine && (
            <p className="feedback">
              <ClipboardCheck size={17} />
              {ended
                ? 'Attendance · ' + c.mine.attendance.toLowerCase()
                : 'Your seat is booked'}
            </p>
          )}
          {c.phase === 'UPCOMING' &&
            (c.mine ? (
              <button
                className="btn"
                disabled={busy}
                onClick={() => act('/bookings/me', 'DELETE')}
              >
                Cancel booking
              </button>
            ) : (
              <button
                className="btn primary"
                disabled={busy || c.booked >= c.capacity}
                onClick={() => act('/bookings', 'POST')}
              >
                {c.booked >= c.capacity ? 'Class full' : 'Reserve seat'}
              </button>
            ))}
        </section>
      )}
      {tutor && (
        <section className="detail-section">
          <h3>
            Class roster <span className="pill">{roster?.length ?? '…'}</span>
          </h3>
          {roster === null ? (
            <small>Loading roster…</small>
          ) : roster.length === 0 ? (
            <small>Student bookings will appear here.</small>
          ) : (
            roster.map((b) => (
              <div key={b.bookingId} className="roster-row">
                <div>
                  <b>{b.name}</b>
                  <small>
                    {b.email}
                    {b.completedAt ? ' · Practice complete' : ''}
                  </small>
                </div>
                {ended ? (
                  <select
                    disabled={busy}
                    aria-label={'Attendance for ' + b.name}
                    value={b.attendance}
                    onChange={(e) =>
                      act('/roster/' + b.bookingId, 'PUT', {
                        attendance: e.target.value,
                      })
                    }
                  >
                    <option value="UNMARKED">Unmarked</option>
                    <option value="PRESENT">Present</option>
                    <option value="ABSENT">Absent</option>
                  </select>
                ) : (
                  <span className="pill">Booked</span>
                )}
              </div>
            ))
          )}
        </section>
      )}
      {(tutor || c.mine) && ended && (
        <section className="detail-section">
          <h3>
            <BookOpen size={18} /> Practice assignment
          </h3>
          {c.assignment ? (
            <>
              <b>{c.assignment.title}</b>
              <p className="instructions">{c.assignment.instructions}</p>
              {!tutor && (
                <button
                  className="btn"
                  disabled={busy || !!c.mine.completedAt}
                  onClick={() => act('/assignment/completion', 'PUT')}
                >
                  {c.mine.completedAt
                    ? 'Practice complete'
                    : 'Mark practice complete'}
                </button>
              )}
            </>
          ) : tutor ? (
            <form
              onSubmit={(e) => {
                e.preventDefault()
                act(
                  '/assignment',
                  'POST',
                  Object.fromEntries(new FormData(e.currentTarget)),
                )
              }}
            >
              <label>
                Assignment title
                <input name="title" required maxLength="120" />
              </label>
              <label>
                Instructions
                <textarea name="instructions" required maxLength="3000" />
              </label>
              <button className="btn primary" disabled={busy}>
                Share assignment
              </button>
            </form>
          ) : (
            <small>Your tutor has not shared an assignment yet.</small>
          )}
        </section>
      )}
    </Dialog>
  )
}
