import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { authApi } from '@/api'
import { clearToken, getToken, setToken } from '@/api/http'
import type { LoginResult, UserInfo } from '@/types'

/**
 * 用户状态：令牌持久化在 localStorage，资料在内存中，刷新页面后自动重新拉取
 */
export const useUserStore = defineStore('user', () => {
  const token = ref<string>(getToken())
  const profile = ref<UserInfo | null>(null)

  const isLogin = computed(() => Boolean(token.value))
  const isAdmin = computed(() => profile.value?.role === 'ADMIN')
  const displayName = computed(() => profile.value?.nickname || profile.value?.username || '')
  const roleText = computed(() => (isAdmin.value ? '管理员' : '普通用户'))

  async function login(username: string, password: string): Promise<LoginResult> {
    const result = await authApi.login({ username, password })
    token.value = result.token
    setToken(result.token)
    await fetchProfile()
    return result
  }

  async function fetchProfile(): Promise<UserInfo> {
    const info = await authApi.me()
    profile.value = info
    return info
  }

  function logout(): void {
    token.value = ''
    profile.value = null
    clearToken()
  }

  return { token, profile, isLogin, isAdmin, displayName, roleText, login, fetchProfile, logout }
})
