<script setup lang="ts">
import { useRouter } from 'vue-router'

const router = useRouter()
</script>

<template>
  <div class="status-page">
    <div class="status-card">
      <div class="status-code">404</div>
      <p>页面不存在，可能已经被移动或删除。</p>
      <el-button type="primary" @click="router.push('/dashboard')">返回工作台</el-button>
    </div>
  </div>
</template>
