<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import type { EChartsOption } from 'echarts'
import { statsApi } from '@/api'
import EChart from '@/components/EChart.vue'
import { formatDate } from '@/utils/format'
import {
  axisLabelStyle,
  categoryColor,
  chartIndigo,
  chartLine,
  chartMuted,
  splitLineStyle,
  tooltipStyle
} from '@/utils/chart'
import type { CategoryStat, Overview, TrendPoint } from '@/types'

const loading = ref(false)
const days = ref(7)
const overview = ref<Overview | null>(null)
const trend = ref<TrendPoint[]>([])
const stat = ref<CategoryStat[]>([])

const cards = computed(() => {
  const o = overview.value
  return [
    { label: '累计待办', value: String(o?.total ?? 0), foot: '全部待办，含已完成' },
    { label: '完成率', value: `${o?.rate ?? 0}%`, foot: `已完成 ${o?.done ?? 0} 条` },
    { label: '今日完成', value: String(o?.doneToday ?? 0), foot: '按完成时间统计' },
    { label: '连续完成天数', value: String(o?.streak ?? 0), foot: '每天至少完成 1 条待办' }
  ]
})

const sums = computed(() =>
  trend.value.reduce(
    (acc, item) => ({ created: acc.created + item.created, done: acc.done + item.done }),
    { created: 0, done: 0 }
  )
)

const totalInCategories = computed(() => stat.value.reduce((sum, item) => sum + item.value, 0))

/** 明细表按日期倒序，最近的一天在最上面 */
const rows = computed(() => [...trend.value].reverse())

const mixOption = computed<EChartsOption>(() => ({
  tooltip: {
    trigger: 'axis',
    ...tooltipStyle,
    axisPointer: { type: 'shadow', shadowStyle: { color: 'rgba(58,65,196,0.05)' } }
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
  grid: { left: 32, right: 10, top: 34, bottom: 22 },
  xAxis: {
    type: 'category',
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
      name: '新建数',
      type: 'bar',
      barMaxWidth: 16,
      itemStyle: { color: '#d9c7a6', borderRadius: [2, 2, 0, 0] },
      emphasis: { itemStyle: { color: '#c6ae86' } },
      data: trend.value.map((t) => t.created)
    },
    {
      name: '完成数',
      type: 'line',
      smooth: 0.32,
      symbol: 'circle',
      symbolSize: 5,
      showSymbol: false,
      lineStyle: { width: 2, color: chartIndigo },
      itemStyle: { color: chartIndigo, borderColor: '#fff', borderWidth: 1.5 },
      data: trend.value.map((t) => t.done)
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
    top: '31%',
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
      center: ['50%', '45%'],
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

/** 单日完成率：当天完成 / 当天新建；当天没新建但有完成时按 100% 处理 */
function dayRate(row: TrendPoint): number {
  if (row.created <= 0) return row.done > 0 ? 100 : 0
  return Math.min(100, Math.round((row.done / row.created) * 100))
}

async function load(): Promise<void> {
  loading.value = true
  try {
    const [o, t, c] = await Promise.all([statsApi.overview(), statsApi.trend(days.value), statsApi.category()])
    overview.value = o
    trend.value = t
    stat.value = c
  } finally {
    loading.value = false
  }
}

async function changeDays(value: string | number | boolean | undefined): Promise<void> {
  days.value = Number(value)
  loading.value = true
  try {
    trend.value = await statsApi.trend(days.value)
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div v-loading="loading" class="page">
    <header class="page-head">
      <div>
        <h2 class="page-title">数据看板</h2>
        <div class="page-meta">
          <span>近 <strong class="mono">{{ days }}</strong> 天新建 {{ sums.created }} 条、完成 {{ sums.done }} 条</span>
          <span class="sep">|</span>
          <span>完成率按天统计</span>
        </div>
      </div>
      <div class="page-actions">
        <el-radio-group :model-value="days" @change="changeDays">
          <el-radio-button :value="7">7 天</el-radio-button>
          <el-radio-button :value="14">14 天</el-radio-button>
          <el-radio-button :value="30">30 天</el-radio-button>
        </el-radio-group>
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
          <h3 class="panel-title">新建 / 完成对比</h3>
          <span class="panel-spacer" />
          <span class="panel-note">柱 = 新建 · 线 = 完成</span>
        </div>
        <div v-if="trend.length" class="panel-body is-chart">
          <EChart :option="mixOption" height="268px" />
        </div>
        <div v-else class="empty-box">所选区间还没有数据，先去新建一条待办吧</div>
      </section>

      <section class="panel">
        <div class="panel-head">
          <h3 class="panel-title">分类分布</h3>
          <span class="panel-spacer" />
          <span class="panel-note">{{ stat.length }} 个分类</span>
        </div>
        <div v-if="stat.length" class="panel-body is-chart">
          <EChart :option="pieOption" height="268px" />
        </div>
        <div v-else class="empty-box">还没有待办数据</div>
      </section>
    </div>

    <section class="panel">
      <div class="panel-head">
        <h3 class="panel-title">每日完成明细</h3>
        <span class="panel-spacer" />
        <span class="panel-note">完成率 = 当天完成 / 当天新建</span>
      </div>
      <el-table :data="rows" empty-text="所选区间还没有数据">
        <el-table-column label="日期" width="150">
          <template #default="{ row }"><span class="mono cell-date">{{ formatDate(row.day) }}</span></template>
        </el-table-column>
        <el-table-column label="新建" width="96" align="center" header-align="center">
          <template #default="{ row }"><span class="mono num">{{ row.created }}</span></template>
        </el-table-column>
        <el-table-column label="完成" width="96" align="center" header-align="center">
          <template #default="{ row }"><span class="mono num">{{ row.done }}</span></template>
        </el-table-column>
        <el-table-column label="完成率" min-width="260">
          <template #default="{ row }">
            <div class="rate-cell">
              <el-progress :percentage="dayRate(row)" :stroke-width="6" :show-text="false" />
              <span class="mono num rate-value">{{ dayRate(row) }}%</span>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </section>
  </div>
</template>

<style scoped>
.cell-date {
  font-size: 11.5px;
}

.num {
  font-size: 12.5px;
  color: var(--tf-ink-2);
}

.rate-cell {
  display: flex;
  align-items: center;
  gap: 12px;
}

.rate-value {
  flex: none;
  width: 42px;
  text-align: right;
  color: var(--tf-ink-muted);
}

:deep(.el-progress) {
  flex: 1;
  width: auto;
}
</style>
