<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import { adminApi } from '@/api'
import { formatDateTime } from '@/utils/format'
import type { UserInfo } from '@/types'

const loading = ref(false)
const list = ref<UserInfo[]>([])
const total = ref(0)

/** 简化处理：管理端账号量不大，一次性取 100 条在前端统计；若账号规模继续增长，应改为后端聚合接口 */
const sample = ref<UserInfo[]>([])
const sampleTotal = ref(0)

const query = reactive({ keyword: '', role: '', status: null as number | null })
const page = reactive({ current: 1, size: 10 })

const cards = computed(() => {
  const users = sample.value
  return [
    { label: '用户总数', value: String(sampleTotal.value), foot: '全部注册账号' },
    { label: '管理员数', value: String(users.filter((u) => u.role === 'ADMIN').length), foot: '拥有后台权限' },
    { label: '普通用户数', value: String(users.filter((u) => u.role === 'USER').length), foot: '仅使用个人功能' },
    { label: '禁用账号数', value: String(users.filter((u) => u.status === 0).length), foot: '无法登录的账号' }
  ]
})

const resetVisible = ref(false)
const resetSaving = ref(false)
const resetTarget = ref<UserInfo | null>(null)
const resetRef = ref<FormInstance>()
const resetForm = reactive({ password: '', confirm: '' })

const resetRules: FormRules = {
  password: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 32, message: '新密码长度为 6-32 个字符', trigger: 'blur' }
  ],
  confirm: [{ required: true, validator: validateResetConfirm, trigger: 'blur' }]
}

function validateResetConfirm(_rule: unknown, value: string, callback: (error?: string | Error) => void): void {
  if (!value) {
    callback(new Error('请再次输入新密码'))
  } else if (value !== resetForm.password) {
    callback(new Error('两次输入的新密码不一致'))
  } else {
    callback()
  }
}

async function loadUsers(): Promise<void> {
  loading.value = true
  try {
    const result = await adminApi.users({
      page: page.current,
      size: page.size,
      keyword: query.keyword.trim() || undefined,
      role: query.role || undefined,
      status: query.status ?? undefined
    })
    list.value = result.records
    total.value = result.total
  } finally {
    loading.value = false
  }
}

async function loadStats(): Promise<void> {
  const result = await adminApi.users({ page: 1, size: 100 })
  sample.value = result.records
  sampleTotal.value = result.total
}

function search(): void {
  page.current = 1
  void loadUsers()
}

function resetQuery(): void {
  query.keyword = ''
  query.role = ''
  query.status = null
  page.current = 1
  void loadUsers()
}

/** el-switch 通过 v-model 已把 row.status 改成新值，请求失败时再拨回去 */
async function changeStatus(row: UserInfo): Promise<void> {
  try {
    await adminApi.changeUserStatus(row.id, row.status)
    const target = sample.value.find((u) => u.id === row.id)
    if (target) target.status = row.status
    ElMessage.success(row.status === 1 ? `已启用 ${row.username}` : `已禁用 ${row.username}`)
  } catch {
    row.status = row.status === 1 ? 0 : 1
  }
}

function openReset(row: UserInfo): void {
  resetTarget.value = row
  resetForm.password = ''
  resetForm.confirm = ''
  resetVisible.value = true
}

async function submitReset(): Promise<void> {
  if (!resetRef.value || !resetTarget.value) return
  const valid = await resetRef.value.validate().catch(() => false)
  if (!valid) return

  resetSaving.value = true
  try {
    await adminApi.resetPassword(resetTarget.value.id, resetForm.password)
    ElMessage.success(`已重置 ${resetTarget.value.username} 的密码`)
    resetVisible.value = false
  } finally {
    resetSaving.value = false
  }
}

onMounted(() => {
  void loadUsers()
  void loadStats()
})
</script>

<template>
  <div class="page">
    <header class="page-head">
      <div>
        <h2 class="page-title">用户管理</h2>
        <div class="page-meta">
          <span>全站账号的检索、启停与密码重置</span>
          <span class="sep">|</span>
          <span class="mono">ADMIN ONLY</span>
        </div>
      </div>
      <div class="page-actions">
        <span class="pill pill--indigo">仅管理员可见</span>
      </div>
    </header>

    <section class="strip">
      <div v-for="c in cards" :key="c.label" class="strip-cell">
        <div class="strip-label">{{ c.label }}</div>
        <div class="strip-value">{{ c.value }}</div>
        <div class="strip-foot">{{ c.foot }}</div>
      </div>
    </section>

    <section class="panel">
      <div class="panel-head">
        <h3 class="panel-title">账号列表</h3>
        <span class="panel-note">{{ total }} ACCOUNTS</span>
        <span class="panel-spacer" />
        <span class="panel-note">禁用后无法登录，数据保留</span>
      </div>

      <div class="panel-body toolbar-body">
        <div class="toolbar">
          <div class="toolbar-group">
            <el-input
              v-model="query.keyword"
              placeholder="用户名 / 昵称"
              clearable
              style="width: 220px"
              @keyup.enter="search"
            >
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
            <el-select v-model="query.role" placeholder="全部角色" style="width: 128px" @change="search">
              <el-option label="全部角色" value="" />
              <el-option label="普通用户" value="USER" />
              <el-option label="管理员" value="ADMIN" />
            </el-select>
            <el-select v-model="query.status" placeholder="全部状态" style="width: 128px" @change="search">
              <el-option label="全部状态" :value="null" />
              <el-option label="正常" :value="1" />
              <el-option label="禁用" :value="0" />
            </el-select>
          </div>
          <span class="toolbar-spacer" />
          <div class="toolbar-group">
            <el-button @click="resetQuery">重置</el-button>
            <el-button type="primary" :icon="Search" @click="search">查询</el-button>
          </div>
        </div>
      </div>

      <div class="table-wrap">
        <el-table v-loading="loading" :data="list">
          <el-table-column label="头像" width="72" align="center" header-align="center">
            <template #default="{ row }">
              <span class="avatar avatar-cell">{{ (row.nickname || row.username).slice(0, 1).toUpperCase() }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="username" label="用户名" min-width="120" />
          <el-table-column prop="nickname" label="昵称" min-width="120" show-overflow-tooltip />
          <el-table-column prop="email" label="邮箱" min-width="180" show-overflow-tooltip>
            <template #default="{ row }">
              <span :class="{ muted: !row.email }">{{ row.email || '未填写' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="角色" width="104">
            <template #default="{ row }">
              <span class="pill" :class="row.role === 'ADMIN' ? 'pill--indigo' : 'pill--low'">
                {{ row.role === 'ADMIN' ? '管理员' : '普通用户' }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="150">
            <template #default="{ row }">
              <div class="status-cell">
                <span class="pill" :class="row.status === 1 ? 'pill--success' : 'pill--low'">
                  {{ row.status === 1 ? '正常' : '禁用' }}
                </span>
                <el-switch
                  v-model="row.status"
                  :active-value="1"
                  :inactive-value="0"
                  :width="34"
                  @change="changeStatus(row)"
                />
              </div>
            </template>
          </el-table-column>
          <el-table-column label="注册时间" width="150">
            <template #default="{ row }">
              <span class="mono cell-date muted">{{ formatDateTime(row.createdAt) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="112" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openReset(row)">重置密码</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <div class="pager-bar">
        <el-pagination
          v-model:current-page="page.current"
          v-model:page-size="page.size"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next, jumper"
          background
          @current-change="loadUsers"
          @size-change="search"
        />
      </div>
    </section>

    <el-dialog v-model="resetVisible" title="重置密码" width="420px" destroy-on-close :close-on-click-modal="false">
      <p class="reset-tip">
        将为账号 <strong class="mono">{{ resetTarget?.username || '—' }}</strong> 设置新的登录密码，重置后请通知本人使用新密码登录。
      </p>
      <el-form ref="resetRef" :model="resetForm" :rules="resetRules" label-position="top">
        <el-form-item label="新密码" prop="password">
          <el-input v-model="resetForm.password" type="password" placeholder="至少 6 位" show-password />
        </el-form-item>
        <el-form-item label="确认新密码" prop="confirm">
          <el-input v-model="resetForm.confirm" type="password" placeholder="请再次输入新密码" show-password />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="resetVisible = false">取消</el-button>
        <el-button type="primary" :loading="resetSaving" @click="submitReset">确定重置</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.toolbar-body {
  padding: 14px 20px;
}

.table-wrap {
  border-top: 1px solid var(--tf-line-soft);
}

.avatar-cell {
  width: 30px;
  height: 30px;
  display: inline-grid;
  place-items: center;
  border-radius: var(--tf-r-sm);
  font-size: 12px;
}

.cell-date {
  font-size: 11.5px;
}

.status-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.reset-tip {
  margin-bottom: 16px;
  padding-bottom: 14px;
  border-bottom: 1px solid var(--tf-line-soft);
  font-size: 12.5px;
  line-height: 1.7;
  color: var(--tf-ink-muted);
}
</style>
