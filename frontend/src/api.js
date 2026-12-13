export async function api(path, method = 'GET', data, signal) {
  const res = await fetch('/api' + path, {
    method,
    credentials: 'same-origin',
    signal,
    headers: {
      'X-TutorSlot': '1',
      ...(data !== undefined && { 'Content-Type': 'application/json' }),
    },
    body: data === undefined ? undefined : JSON.stringify(data),
  })
  const text = await res.text()
  let payload
  try {
    payload = text ? JSON.parse(text) : null
  } catch {
    payload = null
  }
  if (!res.ok) {
    if (res.status === 401 && !path.startsWith('/auth/'))
      window.dispatchEvent(new Event('session-ended'))
    throw Object.assign(
      new Error(payload?.message || `Request failed (HTTP ${res.status})`),
      { status: res.status, code: payload?.code },
    )
  }
  return payload
}
export const day = (d) =>
  new Date(d).toLocaleDateString(undefined, {
    weekday: 'short',
    month: 'short',
    day: 'numeric',
  })
export const time = (d) =>
  new Date(d).toLocaleTimeString(undefined, {
    hour: 'numeric',
    minute: '2-digit',
  })
export const phase = (p) =>
  ({
    UPCOMING: 'Upcoming',
    IN_PROGRESS: 'In progress',
    COMPLETED: 'Completed',
  })[p]
export const initials = (name) =>
  name
    .split(/\s+/)
    .slice(0, 2)
    .map((n) => n[0])
    .join('')
    .toUpperCase()
