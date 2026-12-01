/**
 * Small fetch wrapper for the SRMS backend. All paths are relative to /api, which the
 * Vite dev server proxies to Spring Boot.
 */

const API_BASE = '/api'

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
  const response = await fetch(url, {
    ...init,
    headers: {
      Accept: 'application/json',
      ...(body !== undefined && !isForm ? { 'Content-Type': 'application/json' } : {}),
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
      problem.detail = response.status >= 500 ? 'The server is not reachable. Is the backend running?' : response.statusText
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
