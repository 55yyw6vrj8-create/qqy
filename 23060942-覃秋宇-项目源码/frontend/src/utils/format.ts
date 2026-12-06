import type { Priority, TodoStatus } from '@/types'

/** 兼容 'yyyy-MM-ddTHH:mm:ss' 与 'yyyy-MM-dd HH:mm:ss' 两种后端时间格式 */
function toDate(value?: string | null): Date | null {
  if (!value) return null
  const normalized = value.replace('T', ' ')
  const date = new Date(normalized)
  return Number.isNaN(date.getTime()) ? null : date
}

function pad(n: number): string {
  return n < 10 ? `0${n}` : String(n)
}

export function formatDateTime(value?: string | null): string {
  const date = toDate(value)
  if (!date) return '—'
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`
}

export function formatDate(value?: string | null): string {
  const date = toDate(value)
  if (!date) return '—'
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

/** 截止时间的口语化文案：今天 18:00 / 明天 09:00 / 已逾期 2 天 */
export function dueText(value?: string | null, overdue?: boolean): string {
  const date = toDate(value)
  if (!date) return '未设置'
  const now = new Date()
  const startOfToday = new Date(now.getFullYear(), now.getMonth(), now.getDate())
  const target = new Date(date.getFullYear(), date.getMonth(), date.getDate())
  const diffDays = Math.round((target.getTime() - startOfToday.getTime()) / 86400000)
  const clock = `${pad(date.getHours())}:${pad(date.getMinutes())}`

  if (diffDays === 0) return `今天 ${clock}`
  if (diffDays === 1) return `明天 ${clock}`
  if (diffDays === -1) return `昨天 ${clock}`
  if (diffDays < -1) return overdue ? `已逾期 ${Math.abs(diffDays)} 天` : `${Math.abs(diffDays)} 天前`
  if (diffDays <= 7) return `${diffDays} 天后 ${clock}`
  return `${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${clock}`
}

export function priorityText(priority?: Priority | string): string {
  const map: Record<string, string> = { HIGH: '高', MEDIUM: '中', LOW: '低' }
  return map[priority || 'MEDIUM'] || '中'
}

export function priorityType(priority?: Priority | string): 'danger' | 'warning' | 'info' {
  if (priority === 'HIGH') return 'danger'
  if (priority === 'LOW') return 'info'
  return 'warning'
}

export function statusText(status?: TodoStatus | string): string {
  const map: Record<string, string> = { TODO: '待办', DOING: '进行中', DONE: '已完成' }
  return map[status || 'TODO'] || '待办'
}

export function statusType(status?: TodoStatus | string): 'info' | 'warning' | 'success' {
  if (status === 'DONE') return 'success'
  if (status === 'DOING') return 'warning'
  return 'info'
}
