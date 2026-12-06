<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Refresh } from '@element-plus/icons-vue'
import type { EChartsOption } from 'echarts'
import { announcementApi, statsApi, todoApi } from '@/api'
import EChart from '@/components/EChart.vue'
import { dueText, formatDate, priorityText } from '@/utils/format'
import { splitColumns, useColumnCount } from '@/utils/columns'
import {
  axisLabelStyle,
  categoryColor,
  chartIndigo,
  chartIndigoSoft,
  chartIndigoWash,
  chartLine,
  chartMuted,
  splitLineStyle,
  tooltipStyle
} from '@/utils/chart'
import type { Announcement, CategoryStat, Overview, Todo, TrendPoint } from '@/types'

const loading = ref(false)
const days = ref(7)
const overview = ref<Overview | null>(null)
const trend = ref<TrendPoint[]>([])
const stat = ref<CategoryStat[]>([])
const todayList = ref<Todo[]>([])
const announcements = ref<Announcement[]>([])

const now = new Date()
const pad = (n: number): string => (n < 10 ? `0${n}` : String(n))
const dateStamp = `${now.getFullYear()}.${pad(now.getMonth() + 1)}.${pad(now.getDate())}`
const weekday = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][now.getDay()]

const cards = computed(() => {
  const o = overview.value
  return [
    { label: '今日完成', value: o?.doneToday ?? 0, foot: `累计完成 ${o?.done ?? 0} 条` },
    { label: '连续完成', value: o?.streak ?? 0, foot: '连续每天至少完成 1 条' },
    {
      label: '待办中',
      value: (o?.pending ?? 0) + (o?.doing ?? 0),
      foot: `共 ${o?.total ?? 0} 条，完成率 ${o?.rate ?? 0}%`
    },
    { label: '已逾期', value: o?.overdue ?? 0, foot: '截止时间已过但未完成' }
  ]
})

const totalInCategories = computed(() => stat.value.reduce((sum, item) => sum + item.value, 0))

const trendOption = computed<EChartsOption>(() => ({
  tooltip: {
    trigger: 'axis',
    ...tooltipStyle,
    axisPointer: { type: 'line', lineStyle: { color: '#c9b99c', width: 1 } }
  },
  legend: {
    left: 4,
    top: 2,
    icon: 'roundRect',
    itemWidth: 8,
    itemHeight: 8,
    itemGap: 16,
    textStyle: { color: chartMuted, fontSize: 11.5 }
  },
  grid: { left: 32, right: 22, top: 32, bottom: 22 },
  xAxis: {
    type: 'category',
    boundaryGap: false,
    data: trend.value.map((t) => t.day.slice(5)),
    axisLine: { lineStyle: { color: chartLine } },
    axisTick: { show: false },
    axisLabel: { ...axisLabelStyle, margin: 10 }
  },
  yAxis: {
    type: 'value',
    minInterval: 1,
    splitLine: splitLineStyle,
    axisLabel: axisLabelStyle
  },
  series: [
    {
      name: '完成数',
      type: 'line',
      smooth: 0.32,
      symbol: 'circle',
      symbolSize: 5,
      showSymbol: false,
      lineStyle: { width: 2, color: chartIndigo },
      itemStyle: { color: chartIndigo, borderColor: '#fffdf7', borderWidth: 1.5 },
      areaStyle: { color: chartIndigoWash },
      emphasis: { focus: 'series' },
      data: trend.value.map((t) => t.done)
    },
    {
      name: '新建数',
      type: 'line',
      smooth: 0.32,
      symbol: 'circle',
      symbolSize: 5,
      showSymbol: false,
      lineStyle: { width: 1.5, color: chartIndigoSoft, type: 'dashed' },
      itemStyle: { color: chartIndigoSoft, borderColor: '#fffdf7', borderWidth: 1.5 },
      emphasis: { focus: 'series' },
      data: trend.value.map((t) => t.created)
    }
  ]
}))

const pieOption = computed<EChartsOption>(() => ({
  tooltip: { trigger: 'item', formatter: '{b}：{c} 条（{d}%）', ...tooltipStyle },
  legend: {
    bottom: 0,
    icon: 'circle',
    itemWidth: 7,
    itemHeight: 7,
    itemGap: 14,
    textStyle: { color: chartMuted, fontSize: 11.5 }
  },
  title: {
    text: String(totalInCategories.value),
    subtext: '条待办',
    left: 'center',
    top: '32%',
    textAlign: 'center',
    textStyle: {
      color: '#241f18',
      fontSize: 25,
      fontWeight: 600,
      fontFamily: "'JetBrains Mono', 'Cascadia Mono', Consolas, monospace"
    },
    subtextStyle: { color: '#6f6558', fontSize: 11, lineHeight: 18 }
  },
  series: [
    {
      type: 'pie',
      radius: ['58%', '80%'],
      center: ['50%', '46%'],
      padAngle: 1.5,
      avoidLabelOverlap: true,
      itemStyle: { borderColor: '#fffdf7', borderWidth: 2, borderRadius: 2 },
      label: { show: false },
      labelLine: { show: false },
      emphasis: { scale: true, scaleSize: 4 },
      data: stat.value.map((c, index) => ({
        name: c.name,
        value: c.value,
        itemStyle: { color: categoryColor(c.color, index) }
      }))
    }
  ]
}))

async function loadOverview(): Promise<void> {
  loading.value = true
  try {
    const [o, t, c, tl, a] = await Promise.all([
      statsApi.overview(),
      statsApi.trend(days.value),
      statsApi.category(),
      todoApi.today(),
      announcementApi.publicList()
    ])
    overview.value = o
    trend.value = t
    stat.value = c
    todayList.value = tl
    announcements.value = a
  } finally {
    loading.value = false
  }
}

async function changeDays(value: string | number | boolean | undefined): Promise<void> {
  days.value = Number(value)
  trend.value = await statsApi.trend(days.value)
}

async function finish(todo: Todo): Promise<void> {
  await todoApi.changeStatus(todo.id, 'DONE')
  ElMessage.success('已标记完成')
  await loadOverview()
}

/** 逾期时用「逾期」小印章表达，日期只留天数，避免同一句话出现两次 */
function memoDue(todo: Todo): string {
  const text = dueText(todo.dueDate, todo.overdue)
  return todo.overdue ? text.replace('已逾期 ', '') : text
}

function priorityClass(priority: string): string {
  if (priority === 'HIGH') return 'pill--high'
  if (priority === 'LOW') return 'pill--low'
  return 'pill--medium'
}

function memoTone(todo: Todo): string {
  if (todo.status === 'DOING') return 'tone-doing'
  if (todo.priority === 'HIGH') return 'tone-high'
  if (todo.priority === 'LOW') return 'tone-low'
  return 'tone-medium'
}

const miniCols = useColumnCount((w) => (w < 900 ? 1 : 2))
const todayColumns = computed(() =>
  splitColumns(
    todayList.value.map((t, index) => ({ t, index })),
    miniCols.value
  )
)

const tilts = ['-1.1deg', '0.7deg', '-0.4deg', '1deg', '-0.7deg', '0.35deg', '-0.2deg', '0.9deg']
function memoTilt(index: number): string {
  return tilts[index % tilts.length]
}

onMounted(loadOverview)
</script>

<template>
  <div v-loading="loading" class="page">
    <header class="page-head">
      <div>
        <h2 class="page-title">工作台</h2>
        <div class="page-meta">
          <span class="mono">{{ dateStamp }} · {{ weekday }}</span>
          <span class="sep">|</span>
          <span>今日完成 <strong class="mono">{{ overview?.doneToday ?? 0 }}</strong> 条</span>
          <span class="sep">|</span>
          <span>完成率 <strong class="mono">{{ overview?.rate ?? 0 }}%</strong></span>
        </div>
      </div>
      <div class="page-actions">
        <el-button :icon="Refresh" @click="loadOverview">刷新</el-button>
      </div>
    </header>

    <section class="strip">
      <div v-for="c in cards" :key="c.label" class="strip-cell">
        <div class="strip-label">{{ c.label }}</div>
        <div class="strip-value">{{ c.value }}</div>
        <div class="strip-foot">{{ c.foot }}</div>
      </div>
    </section>

    <div class="grid-2">
      <section class="panel">
        <div class="panel-head">
          <h3 class="panel-title">今日待办</h3>
          <span class="panel-note">{{ todayList.length }} 条</span>
          <span class="panel-spacer" />
          <RouterLink class="panel-link" to="/todos">全部待办 →</RouterLink>
        </div>

        <div v-if="todayList.length" class="panel-body">
          <div class="wall is-mini">
            <div v-for="(column, ci) in todayColumns" :key="ci" class="wall-col">
              <article
                v-for="{ t, index } in column"
                :key="t.id"
                class="memo is-small"
                :class="memoTone(t)"
                :style="{ '--tilt': memoTilt(index) }"
              >
                <div class="memo-top">
                  <span class="memo-cat">
                    <span class="swatch" :style="{ background: t.categoryColor || '#b9a888' }" />
                    {{ t.categoryName || '未分类' }}
                  </span>
                </div>
                <h4 class="memo-title">{{ t.title }}</h4>
                <div class="memo-foot">
                  <span v-if="t.overdue" class="memo-stamp">逾期</span>
                  <span class="memo-due" :class="{ 'is-overdue': t.overdue }">{{ memoDue(t) }}</span>
                  <span class="pill" :class="priorityClass(t.priority)">{{ priorityText(t.priority) }}</span>
                </div>
                <div class="memo-actions">
                  <button type="button" class="memo-action" @click="finish(t)">完成</button>
                </div>
              </article>
            </div>
          </div>
        </div>
        <div v-else class="empty-box">今天没有到期的待办，去「待办清单」贴一张新便签</div>
      </section>

      <div class="stack">
        <section class="panel">
          <div class="panel-head">
            <h3 class="panel-title">完成趋势</h3>
            <span class="panel-spacer" />
            <el-radio-group
              :model-value="days"
              size="small"
              @change="(v: string | number | boolean | undefined) => changeDays(v)"
            >
              <el-radio-button :value="7">7 天</el-radio-button>
              <el-radio-button :value="14">14 天</el-radio-button>
              <el-radio-button :value="30">30 天</el-radio-button>
            </el-radio-group>
          </div>
          <div class="panel-body is-chart">
            <EChart :option="trendOption" height="206px" />
          </div>
        </section>

        <section class="panel">
          <div class="panel-head">
            <h3 class="panel-title">分类分布</h3>
            <span class="panel-spacer" />
            <span class="panel-note">{{ stat.length }} 个分类</span>
          </div>
          <div v-if="stat.length" class="panel-body is-chart">
            <EChart :option="pieOption" height="224px" />
          </div>
          <div v-else class="empty-box">还没有待办数据，贴一条就会出现在这里</div>
        </section>
      </div>
    </div>

    <section class="panel">
      <div class="panel-head">
        <h3 class="panel-title">系统公告</h3>
        <span class="panel-spacer" />
        <span class="panel-note">{{ announcements.length }} 条</span>
      </div>
      <div class="panel-body">
        <div v-if="!announcements.length" class="empty-box">暂无公告</div>
        <article v-for="a in announcements" :key="a.id" class="notice-row">
          <div class="notice-head">
            <span v-if="a.top" class="pill pill--danger" style="padding: 0 6px">置顶</span>
            <h4 class="notice-title">{{ a.title }}</h4>
            <span v-if="a.updatedAt || a.createdAt" class="notice-date mono">
              {{ formatDate(a.updatedAt || a.createdAt) }}
            </span>
          </div>
          <p v-if="a.content" class="notice-body">{{ a.content }}</p>
        </article>
      </div>
    </section>
  </div>
</template>

<style scoped>
.notice-row {
  padding: 13px 0;
  border-bottom: 1px dashed var(--tf-line);
}

.notice-row:last-child {
  border-bottom: none;
  padding-bottom: 2px;
}

.notice-head {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.notice-title {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--tf-ink);
}

.notice-date {
  margin-left: auto;
  font-size: 11px;
  color: var(--tf-ink-faint);
}

.notice-body {
  margin-top: 4px;
  font-size: 12.5px;
  line-height: 1.7;
  color: var(--tf-ink-muted);
  white-space: pre-wrap;
}

.panel-note {
  font-family: var(--tf-font-sans);
  font-size: 11.5px;
}
</style>
