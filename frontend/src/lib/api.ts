import { getSession, notifySessionExpired, saveSession, type AuthSession } from './session'

const API_URL = (import.meta.env.VITE_API_URL || 'http://localhost:8080').replace(/\/$/, '')
let refreshRequest: Promise<AuthSession> | null = null

export class ApiError extends Error {
  constructor(
    message: string,
    public readonly status: number,
  ) {
    super(message)
    this.name = 'ApiError'
  }
}

async function errorMessage(response: Response): Promise<string> {
  const contentType = response.headers.get('content-type') || ''
  if (contentType.includes('application/json')) {
    const body = (await response.json().catch(() => null)) as
      | { message?: string; detail?: string; error?: string }
      | null
    if (body?.message || body?.detail || body?.error) {
      return body.message || body.detail || body.error || response.statusText
    }
  }
  const text = await response.text().catch(() => '')
  return text || `Request failed (${response.status})`
}

async function refreshSession(): Promise<AuthSession> {
  if (refreshRequest) return refreshRequest
  const current = getSession()
  if (!current) throw new ApiError('Your session has expired. Please sign in again.', 401)

  refreshRequest = (async () => {
    const response = await fetch(`${API_URL}/api/auth/refresh`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ refreshToken: current.refreshToken }),
    })
    if (!response.ok) {
      const message = await errorMessage(response)
      if (response.status === 401 || response.status === 400) {
        saveSession(null)
        notifySessionExpired()
      }
      throw new ApiError(message, response.status)
    }
    const tokens = (await response.json()) as AuthSession
    const updated = { ...current, ...tokens }
    saveSession(updated)
    return updated
  })()

  try {
    return await refreshRequest
  } finally {
    refreshRequest = null
  }
}

async function send(path: string, init: RequestInit, token?: string) {
  const headers = new Headers(init.headers)
  if (token) headers.set('Authorization', `Bearer ${token}`)
  if (init.body && !(init.body instanceof FormData) && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json')
  }
  return fetch(`${API_URL}${path}`, { ...init, headers })
}

export async function apiResponse(path: string, init: RequestInit = {}): Promise<Response> {
  const current = getSession()
  let response = await send(path, init, current?.token)
  if (response.status === 401 && current?.refreshToken) {
    const refreshed = await refreshSession()
    response = await send(path, init, refreshed.token)
  }
  if (!response.ok) throw new ApiError(await errorMessage(response), response.status)
  return response
}

export async function api<T>(path: string, init: RequestInit = {}): Promise<T> {
  const response = await apiResponse(path, init)
  const body = await response.text()
  if (!body.trim()) return undefined as T

  if (!(response.headers.get('content-type') || '').includes('json')) {
    return body as T
  }
  return JSON.parse(body) as T
}

export function jsonBody(value: unknown): string {
  return JSON.stringify(value)
}

export function apiUrl(path: string): string {
  return `${API_URL}${path}`
}
