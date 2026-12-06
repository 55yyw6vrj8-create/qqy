<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { Lock, User } from '@element-plus/icons-vue'
import AuthLayout from '@/components/AuthLayout.vue'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const route = useRoute()
const store = useUserStore()

const formRef = ref<FormInstance>()
const loading = ref(false)
const form = reactive({ username: '', password: '' })

const rules: FormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

async function submit(): Promise<void> {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    await store.login(form.username, form.password)
    ElMessage.success('登录成功')
    const redirect = (route.query.redirect as string) || '/dashboard'
    router.replace(redirect)
  } catch {
    /* 错误提示由 axios 拦截器统一处理 */
  } finally {
    loading.value = false
  }
}

function fillDemo(role: 'admin' | 'user'): void {
  form.username = role === 'admin' ? 'admin' : 'demo'
  form.password = role === 'admin' ? 'admin123' : 'demo123'
}
</script>

<template>
  <AuthLayout intro="待办、分类、优先级与截止时间排在同一张清单上；完成率与连续天数会跟着你一起走。">
    <template #headline>今天要做的事，<br />终于清楚了。</template>

    <div class="auth-head">
      <h2>登录</h2>
      <p>用账号密码进入你的待办工作区</p>
    </div>

    <el-form ref="formRef" :model="form" :rules="rules" @keyup.enter="submit">
      <el-form-item prop="username">
        <el-input v-model="form.username" size="large" placeholder="用户名" :prefix-icon="User" />
      </el-form-item>
      <el-form-item prop="password">
        <el-input
          v-model="form.password"
          size="large"
          type="password"
          show-password
          placeholder="密码"
          :prefix-icon="Lock"
        />
      </el-form-item>
      <el-button type="primary" size="large" class="auth-submit" :loading="loading" @click="submit">
        登 录
      </el-button>
    </el-form>

    <div class="auth-demo">
      <div class="auth-demo-label">演示账号</div>
      <div class="auth-demo-actions">
        <button type="button" class="auth-demo-btn" @click="fillDemo('admin')">
          <span class="role">管理员</span>
          <span class="cred">admin · admin123</span>
        </button>
        <button type="button" class="auth-demo-btn" @click="fillDemo('user')">
          <span class="role">普通用户</span>
          <span class="cred">demo · demo123</span>
        </button>
      </div>
    </div>

    <div class="auth-foot">
      还没有账号？<RouterLink to="/register">立即注册</RouterLink>
    </div>
  </AuthLayout>
</template>
