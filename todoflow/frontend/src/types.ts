/** 统一响应结构，与后端 com.todoflow.common.Result 对应 */
export interface Result<T> {
  code: number
  message: string
  data: T
  timestamp: number
}
 
/** 分页结构，与后端 PageResult 对应 */
export interface PageResult<T> {
  records: T[]
  total: number
  current: number
  size: number
}
 
export type TodoStatus = 'TODO' | 'DOING' | 'DONE'
export type Priority = 'LOW' | 'MEDIUM' | 'HIGH'
export type Role = 'USER' | 'ADMIN'
 
export interface UserInfo {
  id: number
  username: string
  nickname?: string
  email?: string
  role: Role
  status: number
  avatar?: string
  createdAt?: string
}
 
export interface LoginResult {
  token: string
  id: number
  username: string
  nickname?: string
  role: Role
  avatar?: string
}
 
export interface Category {
  id: number
  name: string
  color: string
  sortNo: number
  todoCount?: number
  pendingCount?: number
  createdAt?: string
}
 
export interface Todo {
  id: number
  categoryId?: number | null
  categoryName?: string
  categoryColor?: string
  title: string
  content?: string
  status: TodoStatus
  priority: Priority
  dueDate?: string
  completedAt?: string
  overdue?: boolean
  createdAt?: string
  updatedAt?: string
}
 
export interface Announcement {
  id: number
  title: string
  content?: string
  status: 'DRAFT' | 'PUBLISHED'
  top: number
  createdAt?: string
  updatedAt?: string
}
 
export interface Overview {
  total: number
  pending: number
  doing: number
  done: number
  doneToday: number
  overdue: number
  rate: number
  streak: number
}
 
export interface TrendPoint {
  day: string
  done: number
  created: number
}
 
export interface CategoryStat {
  name: string
  color: string
  value: number
}
 
export interface PlatformStats {
  userCount: number
  todoCount: number
  doneCount: number
  categoryCount: number
}
 
export interface TodoQuery {
  page: number
  size: number
  status?: string
  priority?: string
  categoryId?: number | null
  keyword?: string
  sortBy?: string
  asc?: boolean
}
 
export interface UserQuery {
  page: number
  size: number
  keyword?: string
  role?: string
  status?: number | null
}
 
export interface TodoPayload {
  categoryId?: number | null
  title: string
  content?: string
  status?: TodoStatus
  priority?: Priority
  dueDate?: string | null
}
 
export interface CategoryPayload {
  name: string
  color?: string
  sortNo?: number
}
 
export interface AnnouncementPayload {
  title: string
  content?: string
  status?: 'DRAFT' | 'PUBLISHED'
  top?: number
}
