<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { statsApi, userApi } from '@/api'
import { useUserStore } from '@/stores/user'
import { formatDateTime } from '@/utils/format'
import type { Overview } from '@/types'

const user = useUserStore()

const overview = ref<Overview | null>(null)
const profileRef = ref<FormInstance>()
const passwordRef = ref<FormInstance>()
const profileSaving = ref(false)
const passwordSaving = ref(false)

const profileForm = reactive({ nickname: '', email: '', avatar: '' })
const passwordForm = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

const initial = computed(() => (user.displayName || 'U').slice(0, 1).toUpperCase())

const profileRules: FormRules = {
  nickname: [
    { required: true, message: '请输入昵称', trigger: 'blur' },
    { min: 2, max: 20, message: '昵称长度为 2-20 个字符', trigger: 'blur' }
  ],
  email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }]
}

/** 两次输入的新密码必须一致，作为自定义校验器挂在确认密码上 */
function validateConfirm(_rule: unknown, value: string, callback: (error?: string | Error) => void): void {
  if (!value) {
    callback(new Error('请再次输入新密码'))
  } else if (value !== passwordForm.newPassword) {
    callback(new Error('两次输入的新密码不一致'))
  } else {
    callback()
  }
}

const passwordRules: FormRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 32, message: '新密码长度为 6-32 个字符', trigger: 'blur' }
  ],
  confirmPassword: [{ required: true, validator: validateConfirm, trigger: 'blur' }]
}

function fillForm(): void {
  profileForm.nickname = user.profile?.nickname || ''
  profileForm.email = user.profile?.email || ''
  profileForm.avatar = user.profile?.avatar || ''
}

function resetPasswordForm(): void {
  passwordRef.value?.resetFields()
}

async function loadOverview(): Promise<void> {
  overview.value = await statsApi.overview().catch(() => null)
}

async function saveProfile(): Promise<void> {
  if (!profileRef.value) return
  const valid = await profileRef.value.validate().catch(() => false)
  if (!valid) return

  profileSaving.value = true
  try {
    await userApi.updateProfile({
      nickname: profileForm.nickname.trim(),
      email: profileForm.email.trim(),
      avatar: profileForm.avatar.trim()
    })
    await user.fetchProfile()
    fillForm()
    ElMessage.success('基本资料已保存')
  } finally {
    profileSaving.value = false
  }
}

async function savePassword(): Promise<void> {
  if (!passwordRef.value) return
  const valid = await passwordRef.value.validate().catch(() => false)
  if (!valid) return

  passwordSaving.value = true
  try {
    await userApi.changePassword({
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword
    })
    ElMessage.success('密码已修改，请牢记新密码')
    passwordRef.value?.resetFields()
  } finally {
    passwordSaving.value = false
  }
}

onMounted(async () => {
  if (!user.profile) {
    await user.fetchProfile().catch(() => null)
  }
  fillForm()
  await loadOverview()
})
</script>

<template>
  <div class="page">
    <header class="page-head">
      <div>
        <h2 class="page-title">个人中心</h2>
        <div class="page-meta">
          <span>账号资料与安全设置</span>
          <span class="sep">|</span>
          <span class="mono">@{{ user.profile?.username || '—' }}</span>
        </div>
      </div>
    </header>

    <div class="profile-grid">
      <section class="panel">
        <div class="profile-identity">
          <div class="profile-avatar">{{ initial }}</div>
          <div class="profile-name">{{ user.displayName || '未登录' }}</div>
          <div class="profile-account">@{{ user.profile?.username || '—' }}</div>
          <span class="pill" :class="user.isAdmin ? 'pill--indigo' : 'pill--low'">{{ user.roleText }}</span>

          <div class="profile-meta">
            <div class="meta-row">
              <span class="meta-label">注册时间</span>
              <span class="meta-value mono">{{ formatDateTime(user.profile?.createdAt) }}</span>
            </div>
            <div class="meta-row">
              <span class="meta-label">邮箱</span>
              <span class="meta-value">{{ user.profile?.email || '未填写' }}</span>
            </div>
            <div class="meta-row">
              <span class="meta-label">待办总数</span>
              <span class="meta-value mono">{{ overview?.total ?? 0 }} 条</span>
            </div>
            <div class="meta-row">
              <span class="meta-label">已完成</span>
              <span class="meta-value mono">{{ overview?.done ?? 0 }} 条</span>
            </div>
          </div>

          <div class="profile-stat">连续完成 {{ overview?.streak ?? 0 }} 天 · 完成率 {{ overview?.rate ?? 0 }}%</div>
        </div>
      </section>

      <div class="stack">
        <section class="panel">
          <div class="panel-head">
            <h3 class="panel-title">基本资料</h3>
            <span class="panel-spacer" />
            <span class="panel-note">保存后立即生效</span>
          </div>
          <div class="panel-body">
            <p class="form-tip">昵称会显示在侧栏与工作台；头像地址留空则使用昵称首字。</p>
            <el-form ref="profileRef" class="form-col" :model="profileForm" :rules="profileRules" label-position="top">
              <el-form-item label="昵称" prop="nickname">
                <el-input v-model="profileForm.nickname" placeholder="请输入昵称" maxlength="20" show-word-limit />
              </el-form-item>
              <el-form-item label="邮箱" prop="email">
                <el-input v-model="profileForm.email" placeholder="name@example.com" clearable />
              </el-form-item>
              <el-form-item label="头像地址" prop="avatar">
                <el-input v-model="profileForm.avatar" placeholder="https://... 留空则使用昵称首字" clearable />
              </el-form-item>
              <el-form-item style="margin-bottom: 0">
                <el-button type="primary" :loading="profileSaving" @click="saveProfile">保存资料</el-button>
                <el-button @click="fillForm">重置</el-button>
              </el-form-item>
            </el-form>
          </div>
        </section>

        <section class="panel">
          <div class="panel-head">
            <h3 class="panel-title">修改密码</h3>
            <span class="panel-spacer" />
            <span class="panel-note">不少于 6 位</span>
          </div>
          <div class="panel-body">
            <p class="form-tip">修改后当前登录状态仍然有效，下次登录请使用新密码。</p>
            <el-form ref="passwordRef" class="form-col" :model="passwordForm" :rules="passwordRules" label-position="top">
              <el-form-item label="原密码" prop="oldPassword">
                <el-input v-model="passwordForm.oldPassword" type="password" placeholder="请输入当前密码" show-password />
              </el-form-item>
              <el-form-item label="新密码" prop="newPassword">
                <el-input v-model="passwordForm.newPassword" type="password" placeholder="至少 6 位" show-password />
              </el-form-item>
              <el-form-item label="确认新密码" prop="confirmPassword">
                <el-input v-model="passwordForm.confirmPassword" type="password" placeholder="请再次输入新密码" show-password />
              </el-form-item>
              <el-form-item style="margin-bottom: 0">
                <el-button type="primary" :loading="passwordSaving" @click="savePassword">修改密码</el-button>
                <el-button @click="resetPasswordForm">清空</el-button>
              </el-form-item>
            </el-form>
          </div>
        </section>
      </div>
    </div>
  </div>
</template>

<style scoped>
.profile-grid {
  display: grid;
  grid-template-columns: 300px minmax(0, 1fr);
  gap: 18px;
  align-items: start;
}

.form-tip {
  margin-bottom: 18px;
  font-size: 12.5px;
  line-height: 1.65;
  color: var(--tf-ink-muted);
}

.form-col {
  max-width: 620px;
}

@media (max-width: 1024px) {
  .profile-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
