<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { ArrowDown, ArrowUp, Plus, Refresh, Search } from '@element-plus/icons-vue'
import { categoryApi, todoApi } from '@/api'
import { dueText, priorityText, statusText } from '@/utils/format'
import { splitColumns, useColumnCount } from '@/utils/columns'
import type { Category, Priority, Todo, TodoPayload, TodoQuery, TodoStatus } from '@/types'

/** 顶部筛选条件：空字符串表示该维度不过滤 */
interface FilterState {
  keyword: string
  status: string
  priority: string
  categoryId: number | null
}

/** 新建 / 编辑弹窗的表单模型 */
interface TodoFormState {
  id: number | null
  title: string
  categoryId: number | null
  priority: Priority
  dueDate: string
  content: string
}

const loading = ref(false)
const submitting = ref(false)
const dialogVisible = ref(false)
const list = ref<Todo[]>([])
const categories = ref<Category[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const sortBy = ref<'createdAt' | 'dueDate'>('createdAt')
const asc = ref(false)

const filter = reactive<FilterState>({ keyword: '', status: '', priority: '', categoryId: null })

const statusOptions = [
  { value: 'TODO', label: '待办' },
  { value: 'DOING', label: '进行中' },
  { value: 'DONE', label: '已完成' }
]

const priorityOptions = [
  { value: 'HIGH', label: '高' },
  { value: 'MEDIUM', label: '中' },
  { value: 'LOW', label: '低' }
]

const formRef = ref<FormInstance>()
const form = reactive<TodoFormState>(createEmptyForm())
const dialogTitle = computed(() => (form.id === null ? '新建待办' : '编辑待办'))

const colCount = useColumnCount((w) => (w < 760 ? 1 : w < 1100 ? 2 : w < 1380 ? 3 : 4))

/** 行优先分列：第 1 张便签在左上角，阅读顺序不变 */
const wallColumns = computed(() =>
  splitColumns(
    list.value.map((row, index) => ({ row, index })),
    colCount.value
  )
)

const activeFilters = computed(() => {
  let count = 0
  if (filter.keyword.trim()) count += 1
  if (filter.status) count += 1
  if (filter.priority) count += 1
  if (filter.categoryId !== null) count += 1
  return count
})

const rules: FormRules = {
  title: [
    { required: true, message: '请输入待办标题', trigger: 'blur' },
    { max: 100, message: '标题最长 100 个字', trigger: 'blur' }
  ]
}

function createEmptyForm(): TodoFormState {
  return { id: null, title: '', categoryId: null, priority: 'MEDIUM', dueDate: '', content: '' }
}

/** 便签纸色跟着状态与优先级走：进行中、已完成各一色，其余看优先级 */
function memoTone(row: Todo): string {
  if (row.status === 'DONE') return 'is-done'
  if (row.status === 'DOING') return 'tone-doing'
  if (row.priority === 'HIGH') return 'tone-high'
  if (row.priority === 'LOW') return 'tone-low'
  return 'tone-medium'
}

/** 逾期时用「逾期」小印章表达，日期只留天数，避免同一句话出现两次 */
function memoDue(row: Todo): string {
  const text = dueText(row.dueDate, row.overdue)
  return row.overdue ? text.replace('已逾期 ', '') : text
}

/** 手贴的便签不会完全摆正：按序号给固定的小角度，避免每张都不一样地乱 */
const tilts = ['-0.9deg', '0.5deg', '-0.35deg', '0.8deg', '-0.6deg', '0.25deg', '-0.15deg', '0.65deg']
function memoTilt(index: number): string {
  return tilts[index % tilts.length]
}

/** 每三张用图钉，其余用胶带 */
function isPinned(index: number): boolean {
  return index % 3 === 1
}

/** 组装查询参数：status / priority 为空字符串时不过滤，categoryId 清空后传 null */
function buildQuery(): TodoQuery {
  return {
    page: page.value,
    size: size.value,
    status: filter.status || undefined,
    priority: filter.priority || undefined,
    categoryId: filter.categoryId ?? null,
    keyword: filter.keyword.trim() || undefined,
    sortBy: sortBy.value,
    asc: asc.value
  }
}

async function loadList(): Promise<void> {
  loading.value = true
  try {
    const result = await todoApi.page(buildQuery())
    list.value = result.records || []
    total.value = result.total || 0
  } finally {
    loading.value = false
  }
}

async function loadCategories(): Promise<void> {
  categories.value = await categoryApi.list()
}

/** 查询 / 回车搜索：回到第一页 */
function search(): void {
  page.value = 1
  void loadList()
}

function resetFilter(): void {
  Object.assign(filter, { keyword: '', status: '', priority: '', categoryId: null })
  sortBy.value = 'createdAt'
  asc.value = false
  search()
}

function toggleAsc(): void {
  asc.value = !asc.value
  search()
}

function onPageChange(value: number): void {
  page.value = value
  void loadList()
}

function onSizeChange(value: number): void {
  size.value = value
  page.value = 1
  void loadList()
}

/** 下拉清空时组件会给出空字符串，统一归一成 null，避免把非法值带给后端 */
function onCategoryChange(value: unknown): void {
  filter.categoryId = typeof value === 'number' ? value : null
}

function onFormCategoryChange(value: unknown): void {
  form.categoryId = typeof value === 'number' ? value : null
}

function openCreate(): void {
  Object.assign(form, createEmptyForm())
  dialogVisible.value = true
  void nextTick(() => formRef.value?.clearValidate())
}

/** 后端返回 'yyyy-MM-ddTHH:mm:ss'，转成日期选择器 value-format 需要的空格格式 */
function toPickerValue(value?: string | null): string {
  if (!value) return ''
  return value.replace('T', ' ').slice(0, 19)
}

function openEdit(todo: Todo): void {
  Object.assign(form, {
    id: todo.id,
    title: todo.title,
    categoryId: todo.categoryId ?? null,
    priority: todo.priority,
    dueDate: toPickerValue(todo.dueDate),
    content: todo.content ?? ''
  })
  dialogVisible.value = true
  void nextTick(() => formRef.value?.clearValidate())
}

/** 提交前把空格格式的截止时间还原成后端 LocalDateTime 可解析的 ISO 格式 */
function toPayload(): TodoPayload {
  return {
    title: form.title.trim(),
    categoryId: form.categoryId ?? null,
    priority: form.priority,
    content: form.content.trim() || undefined,
    dueDate: form.dueDate ? form.dueDate.replace(' ', 'T') : null
  }
}

async function submit(): Promise<void> {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    if (form.id === null) {
      await todoApi.create(toPayload())
      ElMessage.success('待办已创建')
    } else {
      await todoApi.update(form.id, toPayload())
      ElMessage.success('待办已更新')
    }
    dialogVisible.value = false
    await loadList()
  } finally {
    submitting.value = false
  }
}

async function toggleDone(todo: Todo): Promise<void> {
  const next: TodoStatus = todo.status === 'DONE' ? 'TODO' : 'DONE'
  await todoApi.changeStatus(todo.id, next)
  ElMessage.success(next === 'DONE' ? '已标记完成' : '已取消完成')
  await loadList()
}

async function removeTodo(todo: Todo): Promise<void> {
  try {
    await ElMessageBox.confirm(`确定删除待办「${todo.title}」吗？`, '删除确认', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  await todoApi.remove(todo.id)
  ElMessage.success('待办已删除')
  if (list.value.length === 1 && page.value > 1) page.value -= 1
  await loadList()
}

onMounted(async () => {
  await Promise.all([loadList(), loadCategories()])
})
</script>

<template>
  <div class="page">
    <header class="page-head">
      <div>
        <h2 class="page-title">待办清单</h2>
        <div class="page-meta">
          <span>共 <strong class="mono">{{ total }}</strong> 条待办</span>
          <span class="sep">|</span>
          <span class="meta-hint">纸色跟着状态与优先级：红=高、黄=中、蓝=低、紫=进行中、绿=已完成</span>
          <template v-if="activeFilters">
            <span class="sep">|</span>
            <span class="mono">{{ activeFilters }} 个筛选条件生效</span>
          </template>
        </div>
      </div>
      <div class="page-actions">
        <el-button type="primary" :icon="Plus" @click="openCreate">新建待办</el-button>
      </div>
    </header>

    <section class="panel">
      <div class="panel-head">
        <h3 class="panel-title">全部待办</h3>
        <span class="panel-note">{{ total }} ITEMS</span>
        <span class="panel-spacer" />
        <span class="panel-hint">按当前筛选与排序展示</span>
      </div>

      <div class="panel-body toolbar-body">
        <div class="toolbar">
          <div class="toolbar-group">
            <el-input
              v-model="filter.keyword"
              placeholder="搜索标题或描述"
              clearable
              style="width: 230px"
              @keyup.enter="search"
              @clear="search"
            >
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
            <el-select v-model="filter.status" placeholder="全部状态" style="width: 122px" @change="search">
              <el-option label="全部状态" value="" />
              <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
            <el-select v-model="filter.priority" placeholder="全部优先级" style="width: 122px" @change="search">
              <el-option label="全部优先级" value="" />
              <el-option v-for="item in priorityOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
            <el-select
              v-model="filter.categoryId"
              placeholder="全部分类"
              clearable
              style="width: 132px"
              @change="onCategoryChange"
              @clear="onCategoryChange"
            >
              <el-option v-for="item in categories" :key="item.id" :label="item.name" :value="item.id" />
            </el-select>
          </div>

          <span class="toolbar-spacer" />

          <div class="toolbar-group">
            <el-select v-model="sortBy" style="width: 128px" @change="search">
              <el-option label="按创建时间" value="createdAt" />
              <el-option label="按截止时间" value="dueDate" />
            </el-select>
            <el-button :icon="asc ? ArrowUp : ArrowDown" @click="toggleAsc">{{ asc ? '升序' : '降序' }}</el-button>
            <span class="toolbar-divider" />
            <el-button :icon="Refresh" @click="resetFilter">重置</el-button>
            <el-button type="primary" :icon="Search" @click="search">查询</el-button>
          </div>
        </div>
      </div>
    </section>

    <section v-loading="loading" class="wall">
      <div v-for="(column, ci) in wallColumns" :key="ci" class="wall-col">
        <article
          v-for="{ row, index } in column"
          :key="row.id"
          class="memo"
          :class="[memoTone(row), { 'is-pinned': isPinned(index) }]"
          :style="{ '--tilt': memoTilt(index) }"
        >
          <div class="memo-top">
            <span class="memo-cat">
              <span class="swatch" :style="{ background: row.categoryColor || '#b9a888' }" />
              {{ row.categoryName || '未分类' }}
            </span>
            <span class="memo-prio">{{ priorityText(row.priority) }}优先级</span>
          </div>

          <h4 class="memo-title">{{ row.title }}</h4>
          <p v-if="row.content" class="memo-body">{{ row.content }}</p>

          <div class="memo-foot">
            <span v-if="row.overdue" class="memo-stamp">逾期</span>
            <span class="memo-due" :class="{ 'is-overdue': row.overdue }">{{ memoDue(row) }}</span>
            <span class="memo-status">{{ statusText(row.status) }}</span>
          </div>

          <div class="memo-actions">
            <button type="button" class="memo-action" @click="toggleDone(row)">
              {{ row.status === 'DONE' ? '取消完成' : '完成' }}
            </button>
            <button type="button" class="memo-action" @click="openEdit(row)">编辑</button>
            <button type="button" class="memo-action is-danger" @click="removeTodo(row)">删除</button>
          </div>
        </article>
      </div>
    </section>

    <div v-if="!loading && !list.length" class="panel">
      <div class="empty-box">
        {{ activeFilters ? '没有符合条件的待办，试试放宽筛选条件或点「重置」' : '这面墙还是空的，点右上角「新建待办」贴上第一张便签' }}
      </div>
    </div>

    <div class="pager-bar pager-bar--paper">
      <el-pagination
          :current-page="page"
          :page-size="size"
          :page-sizes="[10, 20, 50]"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          background
        @current-change="onPageChange"
        @size-change="onSizeChange"
      />
    </div>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="520px" :close-on-click-modal="false">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" maxlength="100" show-word-limit placeholder="一句话说清要做什么" />
        </el-form-item>
        <el-form-item label="分类" prop="categoryId">
          <el-select
            v-model="form.categoryId"
            placeholder="不归类"
            clearable
            style="width: 100%"
            @change="onFormCategoryChange"
            @clear="onFormCategoryChange"
          >
            <el-option v-for="item in categories" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="优先级" prop="priority">
          <el-radio-group v-model="form.priority">
            <el-radio-button value="HIGH">高</el-radio-button>
            <el-radio-button value="MEDIUM">中</el-radio-button>
            <el-radio-button value="LOW">低</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="截止时间" prop="dueDate">
          <el-date-picker
            v-model="form.dueDate"
            type="datetime"
            placeholder="选择截止时间"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="描述" prop="content">
          <el-input
            v-model="form.content"
            type="textarea"
            :rows="3"
            maxlength="2000"
            show-word-limit
            placeholder="补充说明，可选；会显示在便签正文里"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.toolbar-body {
  padding: 14px 20px;
}

.wall {
  min-height: 80px;
}
</style>
