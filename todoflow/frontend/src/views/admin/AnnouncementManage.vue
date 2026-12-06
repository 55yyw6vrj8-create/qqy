<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { adminApi } from '@/api'
import { formatDateTime } from '@/utils/format'
import type { Announcement, AnnouncementPayload } from '@/types'

const loading = ref(false)
const list = ref<Announcement[]>([])
const statusFilter = ref('ALL')

const dialogVisible = ref(false)
const saving = ref(false)
const editingId = ref<number | null>(null)
const formRef = ref<FormInstance>()
const form = reactive({ title: '', content: '', status: 'PUBLISHED', top: 0 })

const dialogTitle = computed(() => (editingId.value === null ? '新建公告' : '编辑公告'))

const rules: FormRules = {
  title: [
    { required: true, message: '请输入公告标题', trigger: 'blur' },
    { max: 100, message: '标题不超过 100 个字', trigger: 'blur' }
  ]
}

/** 置顶优先，其余按更新时间倒序 */
const ordered = computed(() => {
  const status = statusFilter.value
  const items = status === 'ALL' ? list.value : list.value.filter((a) => a.status === status)
  return [...items].sort((a, b) => b.top - a.top || (b.updatedAt || '').localeCompare(a.updatedAt || ''))
})

async function load(): Promise<void> {
  loading.value = true
  try {
    list.value = await adminApi.announcements()
  } finally {
    loading.value = false
  }
}

function openCreate(): void {
  editingId.value = null
  form.title = ''
  form.content = ''
  form.status = 'PUBLISHED'
  form.top = 0
  dialogVisible.value = true
}

function openEdit(row: Announcement): void {
  editingId.value = row.id
  form.title = row.title
  form.content = row.content || ''
  form.status = row.status
  form.top = row.top
  dialogVisible.value = true
}

async function submit(): Promise<void> {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  const payload: AnnouncementPayload = {
    title: form.title.trim(),
    content: form.content.trim(),
    status: form.status as AnnouncementPayload['status'],
    top: form.top ? 1 : 0
  }

  saving.value = true
  try {
    if (editingId.value === null) {
      await adminApi.createAnnouncement(payload)
      ElMessage.success('公告已创建')
    } else {
      await adminApi.updateAnnouncement(editingId.value, payload)
      ElMessage.success('公告已更新')
    }
    dialogVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

/** 后端按全量字段更新，切换置顶必须把原标题、内容、状态一并带回 */
async function toggleTop(row: Announcement): Promise<void> {
  await adminApi.updateAnnouncement(row.id, {
    title: row.title,
    content: row.content,
    status: row.status,
    top: row.top ? 0 : 1
  })
  ElMessage.success(row.top ? '已取消置顶' : '已置顶')
  await load()
}

async function remove(row: Announcement): Promise<void> {
  try {
    await ElMessageBox.confirm(`确定删除公告「${row.title}」吗？删除后不可恢复。`, '删除确认', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  await adminApi.removeAnnouncement(row.id)
  ElMessage.success('公告已删除')
  await load()
}

onMounted(load)
</script>

<template>
  <div class="page">
    <header class="page-head">
      <div>
        <h2 class="page-title">公告管理</h2>
        <div class="page-meta">
          <span>发布、置顶与草稿维护</span>
          <span class="sep">|</span>
          <span class="mono">{{ list.length }} 条公告</span>
        </div>
      </div>
      <div class="page-actions">
        <el-button type="primary" :icon="Plus" @click="openCreate">新建公告</el-button>
      </div>
    </header>

    <section class="panel">
      <div class="panel-head">
        <h3 class="panel-title">公告列表</h3>
        <span class="panel-note">{{ ordered.length }} SHOWN</span>
        <span class="panel-spacer" />
        <el-radio-group v-model="statusFilter" size="small">
          <el-radio-button value="ALL">全部</el-radio-button>
          <el-radio-button value="PUBLISHED">已发布</el-radio-button>
          <el-radio-button value="DRAFT">草稿</el-radio-button>
        </el-radio-group>
      </div>

      <el-table
        v-loading="loading"
        :data="ordered"
        empty-text="暂无公告，点击右上角「新建公告」开始撰写"
      >
        <el-table-column label="标题" min-width="280">
          <template #default="{ row }">
            <div class="title-cell">
              <span v-if="row.top" class="pill pill--danger">置顶</span>
              <span class="title-text">{{ row.title }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="104">
          <template #default="{ row }">
            <span class="pill" :class="row.status === 'PUBLISHED' ? 'pill--success' : 'pill--low'">
              {{ row.status === 'PUBLISHED' ? '已发布' : '草稿' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="更新时间" width="158">
          <template #default="{ row }">
            <span class="mono cell-date muted">{{ formatDateTime(row.updatedAt || row.createdAt) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="196" fixed="right">
          <template #default="{ row }">
            <div class="table-actions">
              <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button link type="warning" @click="toggleTop(row)">{{ row.top ? '取消置顶' : '置顶' }}</el-button>
              <el-button link type="danger" @click="remove(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="560px" destroy-on-close :close-on-click-modal="false">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="公告标题" prop="title">
          <el-input v-model="form.title" placeholder="一句话说明本次公告的主题" maxlength="100" show-word-limit />
        </el-form-item>
        <el-form-item label="公告内容" prop="content">
          <el-input
            v-model="form.content"
            type="textarea"
            :rows="6"
            maxlength="2000"
            show-word-limit
            placeholder="支持换行，将按纯文本展示在用户工作台"
          />
        </el-form-item>
        <el-form-item label="发布状态">
          <el-radio-group v-model="form.status">
            <el-radio value="PUBLISHED">立即发布</el-radio>
            <el-radio value="DRAFT">存为草稿</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="是否置顶" style="margin-bottom: 0">
          <el-switch v-model="form.top" :active-value="1" :inactive-value="0" />
          <span class="text-muted" style="margin-left: 10px">置顶公告会排在列表最前面</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">{{ editingId === null ? '创建' : '保存' }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.title-cell {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.title-text {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--tf-ink);
  font-weight: 500;
}

.cell-date {
  font-size: 11.5px;
}
</style>
