import axios, { type AxiosInstance, type InternalAxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'
import type { Result } from '@/types'
 
const TOKEN_KEY = 'todoflow_token'
 
export function getToken(): string {
  return localStorage.getItem(TOKEN_KEY) || ''
}
 
export function setToken(token: string): void {
  localStorage.setItem(TOKEN_KEY, token)
}
 
export function clearToken(): void {
  localStorage.removeItem(TOKEN_KEY)
}
 
const http: AxiosInstance = axios.create({
  baseURL: '/api',
  timeout: 15000
})
 
http.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  const token = getToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})
 
http.interceptors.response.use(
  (response) => {
    const body = response.data as Result<unknown>
    if (body && typeof body.code === 'number' && body.code !== 200) {
      // 业务层返回的 401：清掉令牌并回登录页
      if (body.code === 401) {
        clearToken()
        if (!location.pathname.startsWith('/login')) {
          location.href = '/login'
        }
      }
      ElMessage.error(body.message || '请求失败')
      return Promise.reject(new Error(body.message))
    }
    // 直接返回业务数据，页面里无需再解一层 data
    return body ? (body.data as never) : (null as never)
  },
  (error) => {
    const status = error?.response?.status
    const message: string = error?.response?.data?.message || error.message || '网络异常'
    if (status === 401) {
      clearToken()
      ElMessage.error('登录已过期，请重新登录')
      if (!location.pathname.startsWith('/login')) {
        location.href = '/login'
      }
    } else {
      ElMessage.error(message)
    }
    return Promise.reject(error)
  }
)
 
/** 查询参数统一放宽为 object，避免 interface 无法赋给 Record 的类型摩擦 */
type Params = object | undefined
 
export const request = {
  get: <T>(url: string, params?: Params): Promise<T> =>
    http.get(url, { params }) as unknown as Promise<T>,
  post: <T>(url: string, body?: unknown): Promise<T> =>
    http.post(url, body) as unknown as Promise<T>,
  put: <T>(url: string, body?: unknown, params?: Params): Promise<T> =>
    http.put(url, body, { params }) as unknown as Promise<T>,
  patch: <T>(url: string, body?: unknown, params?: Params): Promise<T> =>
    http.patch(url, body, { params }) as unknown as Promise<T>,
  del: <T>(url: string, params?: Params): Promise<T> =>
    http.delete(url, { params }) as unknown as Promise<T>
}
 
export default http
