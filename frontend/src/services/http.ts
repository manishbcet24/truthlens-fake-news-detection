import axios, { type AxiosError, type InternalAxiosRequestConfig } from 'axios'
import type { AuthResponse } from '../types/api'

const baseURL = import.meta.env.VITE_API_BASE_URL || '/api/v1'
const authTransport = axios.create({ baseURL, withCredentials: true, timeout: 20_000 })
export const http = axios.create({ baseURL, withCredentials: true, timeout: 20_000 })

let accessToken: string | null = null
let csrfToken: string | null = null
let refreshInFlight: Promise<AuthResponse> | null = null

export function setSession(access: string | null, csrf: string | null) {
  accessToken = access
  csrfToken = csrf
}

export function getCsrfToken() {
  return csrfToken
}

export function clearSession() {
  accessToken = null
}

export async function primeCsrfToken() {
  const { data } = await authTransport.get<{ csrfToken: string }>('/auth/csrf')
  csrfToken = data.csrfToken
  return csrfToken
}

export async function refreshSession(): Promise<AuthResponse> {
  if (!csrfToken) await primeCsrfToken()
  if (!refreshInFlight) {
    refreshInFlight = authTransport.post<AuthResponse>('/auth/refresh', {}, {
      headers: { 'X-CSRF-Token': csrfToken ?? '' },
    }).then(({ data }) => {
      accessToken = data.accessToken
      csrfToken = data.csrfToken
      return data
    }).finally(() => {
      refreshInFlight = null
    })
  }
  return refreshInFlight
}

http.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  if (accessToken) config.headers.Authorization = `Bearer ${accessToken}`
  return config
})

http.interceptors.response.use((response) => response, async (error: AxiosError) => {
  const original = error.config as (InternalAxiosRequestConfig & { _truthlensRetried?: boolean }) | undefined
  const authRoute = original?.url?.startsWith('/auth/') ?? false
  if (error.response?.status !== 401 || !original || original._truthlensRetried || authRoute) {
    return Promise.reject(error)
  }
  original._truthlensRetried = true
  try {
    const session = await refreshSession()
    original.headers.Authorization = `Bearer ${session.accessToken}`
    return http.request(original)
  } catch (refreshError) {
    clearSession()
    window.dispatchEvent(new Event('truthlens:session-expired'))
    return Promise.reject(refreshError)
  }
})
