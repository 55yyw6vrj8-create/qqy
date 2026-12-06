<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  Bell,
  Collection,
  DataAnalysis,
  Expand,
  Fold,
  List,
  Odometer,
  User,
  UserFilled
} from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { authApi } from '@/api'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

const collapsed = ref(false)
const mobileOpen = ref(false)
const isNarrow = ref(false)

const activeMenu = computed(() => route.path)
const pageTitle = computed(() => (route.meta.title as string) || '工作台')
const roleBadge = computed(() => (store.isAdmin ? '管理员' : '普通用户'))
const initial = computed(() => (store.displayName || 'U').slice(0, 1).toUpperCase())

const today = new Date()
const dateText = `${today.getFullYear()}.${pad(today.getMonth() + 1)}.${pad(today.getDate())}`

function pad(n: number): string {
  return n < 10 ? `0${n}` : String(n)
}

const workspace = [
  { path: '/dashboard', title: '工作台', icon: Odometer },
  { path: '/todos', title: '待办清单', icon: List },
  { path: '/categories', title: '分类管理', icon: Collection },
  { path: '/stats', title: '数据看板', icon: DataAnalysis },
  { path: '/profile', title: '个人中心', icon: User }
]

const adminMenu = [
  { path: '/admin/users', title: '用户管理', icon: UserFilled },
  { path: '/admin/announcements', title: '公告管理', icon: Bell }
]

function syncViewport(): void {
  isNarrow.value = window.innerWidth < 900
  if (!isNarrow.value) mobileOpen.value = false
}

function toggleRail(): void {
  if (isNarrow.value) {
    mobileOpen.value = !mobileOpen.value
  } else {
    collapsed.value = !collapsed.value
  }
}

function closeOnMobile(): void {
  if (isNarrow.value) mobileOpen.value = false
}

async function handleCommand(command: string): Promise<void> {
  if (command === 'profile') {
    router.push('/profile')
    return
  }
  if (command !== 'logout') return

  const confirmed = await ElMessageBox.confirm('退出后需要重新登录才能继续管理待办。', '退出登录', {
    confirmButtonText: '退出',
    cancelButtonText: '继续留着',
    type: 'warning'
  }).catch(() => false)
  if (!confirmed) return

  try {
    await authApi.logout()
  } catch {
    /* 无状态 JWT：接口失败不影响本地清理 */
  }
  store.logout()
  ElMessage.success('已退出登录')
  router.push('/login')
}

onMounted(() => {
  syncViewport()
  window.addEventListener('resize', syncViewport)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', syncViewport)
})
</script>

<template>
  <div class="app-shell">
    <div v-if="mobileOpen" class="rail-scrim" @click="mobileOpen = false" />

    <aside class="rail" :class="{ 'is-mini': collapsed && !isNarrow, 'is-open': mobileOpen }">
      <div class="rail-brand">
        <span class="rail-mark">TF</span>
        <span class="rail-brand-text">
          <span class="rail-name">TodoFlow</span>
          <span class="rail-version">v1.0 · 待办与分类</span>
        </span>
      </div>

      <nav class="rail-nav">
        <div class="rail-label">工作区</div>
        <RouterLink
          v-for="m in workspace"
          :key="m.path"
          :to="m.path"
          class="rail-item"
          :class="{ 'is-active': activeMenu === m.path }"
          @click="closeOnMobile"
        >
          <el-icon class="rail-icon"><component :is="m.icon" /></el-icon>
          <span>{{ m.title }}</span>
        </RouterLink>

        <template v-if="store.isAdmin">
          <div class="rail-label">管理</div>
          <RouterLink
            v-for="m in adminMenu"
            :key="m.path"
            :to="m.path"
            class="rail-item"
            :class="{ 'is-active': activeMenu === m.path }"
            @click="closeOnMobile"
          >
            <el-icon class="rail-icon"><component :is="m.icon" /></el-icon>
            <span>{{ m.title }}</span>
          </RouterLink>
        </template>
      </nav>

      <div class="rail-foot">
        <el-dropdown trigger="click" placement="top-start" @command="handleCommand">
          <button class="rail-user" type="button">
            <span class="rail-avatar">{{ initial }}</span>
            <span class="rail-user-text">
              <span class="rail-user-name">{{ store.displayName || '未登录' }}</span>
              <span class="rail-user-role">{{ roleBadge }}</span>
            </span>
          </button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile">个人中心</el-dropdown-item>
              <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </aside>

    <div class="main">
      <header class="chrome">
        <div class="chrome-left">
          <button class="chrome-toggle" type="button" :aria-label="collapsed ? '展开导航' : '收起导航'" @click="toggleRail">
            <el-icon><component :is="collapsed && !isNarrow ? Expand : Fold" /></el-icon>
          </button>
          <div class="chrome-path">
            <span class="chrome-root">TODOFLOW</span>
            <span class="chrome-sep">/</span>
            <span class="chrome-page">{{ pageTitle }}</span>
          </div>
        </div>

        <div class="chrome-right">
          <span class="chrome-date">{{ dateText }}</span>
          <span class="pill chrome-role" :class="store.isAdmin ? 'pill--indigo' : 'pill--low'">{{ roleBadge }}</span>
          <el-dropdown trigger="click" @command="handleCommand">
            <button class="chrome-user" type="button">
              <span class="avatar">{{ initial }}</span>
              <span class="chrome-user-name">{{ store.displayName || '未登录' }}</span>
            </button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="content">
        <router-view v-slot="{ Component }">
          <component :is="Component" />
        </router-view>
      </main>
    </div>
  </div>
</template>

<style scoped>
.rail-scrim {
  position: fixed;
  inset: 0;
  z-index: 30;
  background: rgba(16, 21, 38, 0.34);
  backdrop-filter: blur(2px);
}

.rail-brand-text {
  display: flex;
  flex-direction: column;
  gap: 1px;
  overflow: hidden;
}

.rail.is-mini .rail-brand-text,
.rail.is-mini .rail-user-text {
  display: none;
}

.rail-user-text {
  display: flex;
  flex-direction: column;
  gap: 1px;
  overflow: hidden;
}
</style>
