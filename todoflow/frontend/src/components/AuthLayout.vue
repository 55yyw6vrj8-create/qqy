<script setup lang="ts">
withDefaults(
  defineProps<{
    intro: string
    wide?: boolean
  }>(),
  { wide: false }
)

const today = new Date()
const pad = (n: number): string => (n < 10 ? `0${n}` : String(n))
const stamp = `${pad(today.getMonth() + 1)}.${pad(today.getDate())}`
const weekday = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][today.getDay()]

const previewRows = [
  { title: '整理周会纪要', done: true },
  { title: '提交课程设计文档', done: true },
  { title: '回复导师邮件', done: false, due: '18:00' },
  { title: '跑步 30 分钟', done: false }
]
</script>

<template>
  <div class="auth-shell">
    <section class="auth-visual">
      <div class="auth-brandline">
        <span class="rail-mark">TF</span>
        <span class="auth-brand-name">TodoFlow</span>
        <span class="auth-stamp">{{ stamp }} {{ weekday }}</span>
      </div>

      <div class="auth-copy">
        <h1><slot name="headline" /></h1>
        <p>{{ intro }}</p>
      </div>

      <div class="auth-preview">
        <div class="auth-preview-head">
          <span class="auth-preview-day">今日待办</span>
          <span class="auth-preview-count">2 / 4 完成</span>
        </div>
        <div
          v-for="row in previewRows"
          :key="row.title"
          class="auth-preview-row"
          :class="{ 'is-done': row.done }"
        >
          <span class="auth-preview-box" />
          <span>{{ row.title }}</span>
          <span v-if="row.due" class="auth-preview-count" style="margin-left: auto">{{ row.due }}</span>
        </div>
        <div class="auth-preview-bar"><span style="width: 50%" /></div>
        <div class="auth-preview-foot">
          <span>界面预览</span>
          <span>TF / TODAY</span>
        </div>
      </div>
    </section>

    <section class="auth-form-side">
      <div class="auth-panel" :class="{ 'is-wide': wide }">
        <slot />
      </div>
    </section>
  </div>
</template>
