import { request } from './http'
import type {
  Announcement,
  AnnouncementPayload,
  Category,
  CategoryPayload,
  CategoryStat,
  LoginResult,
  Overview,
  PageResult,
  PlatformStats,
  Todo,
  TodoPayload,
  TodoQuery,
  TrendPoint,
  UserInfo,
  UserQuery
} from '@/types'
 
/** 认证 */
export const authApi = {
  login: (data: { username: string; password: string }) =>
    request.post<LoginResult>('/auth/login', data),
  register: (data: { username: string; password: string; nickname?: string; email?: string }) =>
    request.post<UserInfo>('/auth/register', data),
  logout: () => request.post<null>('/auth/logout'),
  me: () => request.get<UserInfo>('/auth/me')
}
 
/** 个人中心 */
export const userApi = {
  updateProfile: (data: { nickname?: string; email?: string; avatar?: string }) =>
    request.put<UserInfo>('/users/me', data),
  changePassword: (data: { oldPassword: string; newPassword: string }) =>
    request.put<null>('/users/me/password', data)
}
 
/** 待办 */
export const todoApi = {
  page: (params: TodoQuery) => request.get<PageResult<Todo>>('/todos', params),
  today: () => request.get<Todo[]>('/todos/today'),
  detail: (id: number) => request.get<Todo>(`/todos/${id}`),
  create: (data: TodoPayload) => request.post<Todo>('/todos', data),
  update: (id: number, data: TodoPayload) => request.put<Todo>(`/todos/${id}`, data),
  changeStatus: (id: number, status: string) =>
    request.patch<Todo>(`/todos/${id}/status`, undefined, { status }),
  remove: (id: number) => request.del<null>(`/todos/${id}`)
}
 
/** 分类 */
export const categoryApi = {
  list: () => request.get<Category[]>('/categories'),
  create: (data: CategoryPayload) => request.post<Category>('/categories', data),
  update: (id: number, data: CategoryPayload) => request.put<Category>(`/categories/${id}`, data),
  remove: (id: number) => request.del<null>(`/categories/${id}`)
}
 
/** 统计 */
export const statsApi = {
  overview: () => request.get<Overview>('/stats/overview'),
  trend: (days = 7) => request.get<TrendPoint[]>('/stats/trend', { days }),
  category: () => request.get<CategoryStat[]>('/stats/category')
}
 
/** 公告（公开） */
export const announcementApi = {
  publicList: () => request.get<Announcement[]>('/announcements/public')
}
 
/** 管理员 */
export const adminApi = {
  users: (params: UserQuery) => request.get<PageResult<UserInfo>>('/admin/users', params),
  changeUserStatus: (id: number, status: number) =>
    request.put<UserInfo>(`/admin/users/${id}/status`, undefined, { status }),
  resetPassword: (id: number, newPassword: string) =>
    request.put<null>(`/admin/users/${id}/password`, { newPassword }),
  stats: () => request.get<PlatformStats>('/admin/stats'),
  announcements: () => request.get<Announcement[]>('/admin/announcements'),
  createAnnouncement: (data: AnnouncementPayload) =>
    request.post<Announcement>('/admin/announcements', data),
  updateAnnouncement: (id: number, data: AnnouncementPayload) =>
    request.put<Announcement>(`/admin/announcements/${id}`, data),
  removeAnnouncement: (id: number) => request.del<null>(`/admin/announcements/${id}`)
}
