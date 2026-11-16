import axios from 'axios'
import { useToastStore } from '../stores/toast'

const TOKEN_KEY = 'pathloom_token'

export const tokenStore = {
  get: () => localStorage.getItem(TOKEN_KEY) ?? '',
  set: (token: string) => localStorage.setItem(TOKEN_KEY, token),
  clear: () => localStorage.removeItem(TOKEN_KEY)
}

const http = axios.create({
  baseURL: import.meta.env.VITE_API_BASE ?? '',
  timeout: 45000
})

http.interceptors.request.use((config) => {
  const token = tokenStore.get()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body && typeof body.code === 'number') {
      if (body.code === 0) {
        return body.data
      }
      const error = new Error(body.message || '请求失败')
      ;(error as any).code = body.code
      return Promise.reject(error)
    }
    return body
  },
  (error) => {
    const status = error?.response?.status
    const body = error?.response?.data
    const message = body?.message || error.message || '网络异常'
    if (status === 401) {
      tokenStore.clear()
      if (!window.location.hash.includes('/login')) {
        window.location.hash = '#/login'
      }
    } else {
      useToastStore().push('error', message)
    }
    return Promise.reject(new Error(message))
  }
)

export const get = <T>(url: string, params?: Record<string, unknown>): Promise<T> =>
  http.get(url, { params }) as unknown as Promise<T>

export const post = <T>(url: string, data?: unknown, params?: Record<string, unknown>): Promise<T> =>
  http.post(url, data, { params }) as unknown as Promise<T>

export const put = <T>(url: string, data?: unknown): Promise<T> =>
  http.put(url, data) as unknown as Promise<T>

export default http
