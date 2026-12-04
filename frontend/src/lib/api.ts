/**
 * Small fetch wrapper for the SRMS backend. All paths are relative to /api, which the
 * Vite dev server proxies to Spring Boot.
 */

const API_BASE = '/api'

const UNSAFE_METHODS = new Set(['POST', 'PUT', 'PATCH', 'DELETE'])

/** Fired when the backend says the session is gone (401), so the app can show the login page. */
export const UNAUTHORIZED_EVENT = 'srms:unauthorized'

function readCookie(name: string): string | undefined {
  return document.cookie
    .split('; ')
    .find((part) => part.startsWith(`${name}=`))
    ?.slice(name.length + 1)
}

/**
 * The backend rejects changes that don't echo the XSRF-TOKEN cookie in the X-XSRF-TOKEN header (CSRF protection).
 * The cookie is cleared on login/logout, so fetch a fresh one when it is missing.
 */
async function csrfToken(): Promise<string | undefined> {
  let token = readCookie('XSRF-TOKEN')
  if (!token) {
    await fetch(API_BASE + '/auth/csrf', { credentials: 'same-origin' })
    token = readCookie('XSRF-TOKEN')
  }
  return token ? decodeURIComponent(token) : undefined
}

/** Error body returned by the backend (RFC 9457 problem detail). */
export interface ProblemDetail {
  title?: string
  status?: number
  detail?: string
  /** Field name -> message, present on validation failures (400). */
  errors?: Record<string, string>
}

export class ApiError extends Error {
  readonly status: number
  readonly problem: ProblemDetail

  constructor(status: number, problem: ProblemDetail) {
    super(problem.detail || problem.title || `Request failed with status ${status}`)
    this.name = 'ApiError'
    this.status = status
    this.problem = problem
  }

  get fieldErrors(): Record<string, string> {
    return this.problem.errors ?? {}
  }
}

type Query = Record<string, string | number | boolean | undefined | null>

export interface RequestOptions extends Omit<RequestInit, 'body'> {
  query?: Query
  /** Plain objects are sent as JSON; FormData is sent as multipart. */
  body?: unknown
}

export async function apiRequest<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const { query, body, headers, ...init } = options

  const url = new URL(API_BASE + path, window.location.origin)
  for (const [key, value] of Object.entries(query ?? {})) {
    if (value !== undefined && value !== null && value !== '') {
      url.searchParams.set(key, String(value))
    }
  }

  const isForm = body instanceof FormData
  const method = (init.method ?? 'GET').toUpperCase()
  const xsrf = UNSAFE_METHODS.has(method) ? await csrfToken() : undefined
  const response = await fetch(url, {
    ...init,
    credentials: 'same-origin',
    headers: {
      Accept: 'application/json',
      ...(body !== undefined && !isForm ? { 'Content-Type': 'application/json' } : {}),
      ...(xsrf ? { 'X-XSRF-TOKEN': xsrf } : {}),
      ...headers,
    },
    body: body === undefined ? undefined : isForm ? body : JSON.stringify(body),
  })

  if (!response.ok) {
    let problem: ProblemDetail = { status: response.status }
    try {
      problem = await response.json()
    } catch {
      // Body was not JSON (e.g. proxy error when the backend is down).
      problem.detail = response.status >= 500 ? 'The server is not reachable.' : response.statusText
    }
    // A 401 from the login call itself means a wrong password, not an expired session.
    if (response.status === 401 && path !== '/auth/login') {
      window.dispatchEvent(new Event(UNAUTHORIZED_EVENT))
    }
    throw new ApiError(response.status, problem)
  }

  if (response.status === 204) {
    return undefined as T
  }
  return (await response.json()) as T
}

export const api = {
  get: <T>(path: string, query?: Query) => apiRequest<T>(path, { method: 'GET', query }),
  post: <T>(path: string, body?: unknown) => apiRequest<T>(path, { method: 'POST', body }),
  put: <T>(path: string, body?: unknown) => apiRequest<T>(path, { method: 'PUT', body }),
  patch: <T>(path: string, body?: unknown) => apiRequest<T>(path, { method: 'PATCH', body }),
  delete: <T = void>(path: string) => apiRequest<T>(path, { method: 'DELETE' }),
}

/** Paged list shape returned by the backend. */
export interface PageResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}
