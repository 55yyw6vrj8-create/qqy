<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { InfoFilled, Plus } from '@element-plus/icons-vue'
import { categoryApi } from '@/api'
import { formatDateTime } from '@/utils/format'
import type { Category, CategoryPayload } from '@/types'

const loading = ref(false)
const saving = ref(false)
const list = ref<Category[]>([])
const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const formRef = ref<FormInstance>()

const form = reactive({ name: '', color: '#2b5f8e', sortNo: 1 })
const predefineColors = [
  '#2b5f8e',
  '#2f6b4f',
  '#b07d2a',
  '#a8342a',
  '#6b4f86',
  '#6f6558',
  '#b4732f',
  '#3f7d7a',
  '#8a5a3b',
  '#4a6b8a'
]
const rules: FormRules = {
  name: [
    { required: true, message: '请输入分类名称', trigger: 'blur' },
    { max: 32, message: '分类名称最多 32 个字', trigger: 'blur' }
  ]
}

/** 四个小指标全部由分类列表聚合而来 */
const metrics = computed(() => {
  const rows = list.value
  const sum = (key: 'todoCount' | 'pendingCount'): number => rows.reduce((acc, c) => acc + (c[key] ?? 0), 0)
  const top = rows.reduce<Category | null>(
    (best, c) => (!best || (c.todoCount ?? 0) > (best.todoCount ?? 0) ? c : best),
    null
  )
  return [
    { label: '分类总数', value: String(rows.length), foot: '仅统计当前账号的分类', small: false },
    { label: '覆盖待办数', value: String(sum('todoCount')), foot: '已归入分类的待办', small: false },
    { label: '未完成待办数', value: String(sum('pendingCount')), foot: '这些分类下还没做完的', small: false },
    {
      label: '最多使用的分类',
      value: top?.name || '—',
      foot: top ? `${top.todoCount ?? 0} 条待办` : '暂无数据',
      small: true
    }
  ]
})

async function load(): Promise<void> {
  loading.value = true
  try {
    list.value = await categoryApi.list()
  } finally {
    loading.value = false
  }
}

/** 传 null 打开新建，传行数据打开编辑 */
function openDialog(row: Category | null): void {
  editingId.value = row?.id ?? null
  form.name = row?.name ?? ''
  form.color = row?.color || '#2b5f8e'
  form.sortNo = row?.sortNo ?? Math.min(999, list.value.length + 1)
  dialogVisible.value = true
  formRef.value?.clearValidate()
}

async function submit(): Promise<void> {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  const payload: CategoryPayload = { name: form.name.trim(), color: form.color, sortNo: form.sortNo }
  saving.value = true
  try {
    if (editingId.value === null) {
      await categoryApi.create(payload)
      ElMessage.success('分类已创建')
    } else {
      await categoryApi.update(editingId.value, payload)
      ElMessage.success('分类已更新')
    }
    dialogVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function remove(row: Category): Promise<void> {
  try {
    await ElMessageBox.confirm(
      `删除后「${row.name}」下的待办会变成未分类；该分类下仍有未完成待办时无法删除。`,
      `删除分类「${row.name}」`,
      { type: 'warning', confirmButtonText: '确认删除', cancelButtonText: '再想想' }
    )
  } catch {
    return
  }
  try {
    await categoryApi.remove(row.id)
    ElMessage.success('分类已删除')
  } catch {
    // 400 等业务异常已由 http 拦截器统一提示，这里只需要刷新列表
  } finally {
    await load()
  }
}

onMounted(load)
</script>

<template>
  <div v-loading="loading" class="page">
    <header class="page-head">
      <div>
        <h2 class="page-title">分类管理</h2>
        <div class="page-meta">
          <span>分类是待办的骨架，颜色与排序会同步到便签墙和数据看板</span>
          <span class="sep">|</span>
          <span class="mono">{{ list.length }} 个分类</span>
        </div>
      </div>
      <div class="page-actions">
        <el-button type="primary" :icon="Plus" @click="openDialog(null)">新建分类</el-button>
      </div>
    </header>

    <section class="strip">
      <div v-for="m in metrics" :key="m.label" class="strip-cell">
        <div class="strip-label">{{ m.label }}</div>
        <div class="strip-value" :class="{ 'is-small': m.small }">{{ m.value }}</div>
        <div class="strip-foot">{{ m.foot }}</div>
      </div>
    </section>

    <section class="panel">
      <div class="panel-head">
        <h3 class="panel-title">分类贴纸</h3>
        <span class="panel-note">{{ list.length }} CATEGORIES</span>
        <span class="panel-spacer" />
        <span class="panel-hint">排序号越小越靠前</span>
      </div>

      <div class="panel-body is-flush">
        <div class="note-wrap">
          <div class="note">
            <el-icon><InfoFilled /></el-icon>
            <span>删除规则：分类下仍有未完成待办时无法删除，请先完成这些待办或把它们移到其它分类。</span>
          </div>
        </div>

        <div v-if="list.length" class="sticker-grid">
          <article
            v-for="row in list"
            :key="row.id"
            class="sticker"
            :style="{ '--cat': row.color || '#b9a888' }"
          >
            <div class="sticker-top">
              <span class="sticker-chip" />
              <span class="sticker-name">{{ row.name }}</span>
              <span class="sticker-hex">{{ row.color || '—' }}</span>
            </div>

            <div class="sticker-counts">
              <span><span class="sticker-count">{{ row.todoCount ?? 0 }}</span>条待办</span>
              <span><span class="sticker-count">{{ row.pendingCount ?? 0 }}</span>条未完成</span>
              <span class="sticker-hex">排序 #{{ row.sortNo }}</span>
            </div>

            <div class="sticker-foot">
              <span class="mono">{{ formatDateTime(row.createdAt) }}</span>
              <span class="sticker-actions">
                <button type="button" class="sticker-action" @click="openDialog(row)">编辑</button>
                <button type="button" class="sticker-action is-danger" @click="remove(row)">删除</button>
              </span>
            </div>
          </article>

          <button type="button" class="sticker is-add" @click="openDialog(null)">
            <span><el-icon><Plus /></el-icon> 新建分类</span>
          </button>
        </div>

        <div v-else class="empty-box">还没有分类，先贴一张分类贴纸</div>
      </div>
    </section>

    <el-dialog v-model="dialogVisible" :title="editingId === null ? '新建分类' : '编辑分类'" width="440px">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="submit">
        <el-form-item label="分类名称" prop="name">
          <el-input v-model="form.name" maxlength="32" show-word-limit placeholder="例如：工作、学习、生活" />
        </el-form-item>
        <el-form-item label="颜色" prop="color">
          <div class="swatch-row">
            <el-color-picker v-model="form.color" :predefine="predefineColors" />
            <span class="hex">{{ form.color }}</span>
          </div>
        </el-form-item>
        <el-form-item label="排序号" prop="sortNo">
          <el-input-number v-model="form.sortNo" :min="0" :max="999" controls-position="right" />
          <span class="text-muted" style="margin-left: 10px">数字越小越靠前</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.note-wrap {
  padding: 14px 20px 4px;
}

.sticker.is-add {
  font: inherit;
  color: var(--tf-ink-muted);
}

.sticker.is-add .el-icon {
  margin-right: 4px;
  vertical-align: -2px;
}
</style>
