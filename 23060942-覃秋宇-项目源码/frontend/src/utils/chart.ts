/**
 * 图表主题：与便签墙的纸质配色保持一致。
 * ECharts 只能吃字面量颜色，所以这里集中维护，页面里不再散落十六进制值。
 */
export const chartInk = '#241f18'
export const chartMuted = '#5c5347'
export const chartFaint = '#6f6558'
export const chartLine = '#dfd3bf'
export const chartLineSoft = '#ece2d1'
export const chartIndigo = '#2b5f8e'
export const chartIndigoSoft = '#9db4c8'
export const chartIndigoWash = 'rgba(43, 95, 142, 0.13)'

export const chartMono =
  "'JetBrains Mono', 'Cascadia Mono', 'SFMono-Regular', 'Cascadia Code', Consolas, monospace"

/** 分类分布没有设置颜色时的回退顺序（纸色系） */
export const seriesPalette = ['#2b5f8e', '#2f6b4f', '#b07d2a', '#a8342a', '#6b4f86', '#6f6558']

export const axisLabelStyle = {
  color: chartFaint,
  fontSize: 10.5,
  fontFamily: chartMono
}

export const splitLineStyle = {
  lineStyle: { color: chartLineSoft, type: 'solid' as const }
}

export const tooltipStyle = {
  backgroundColor: chartInk,
  borderWidth: 0,
  padding: [7, 10] as [number, number],
  textStyle: { color: '#fdf6e8', fontSize: 12 },
  extraCssText: 'border-radius:4px;box-shadow:0 18px 36px -18px rgba(36,29,22,.5);'
}

export function categoryColor(value: string | undefined, index: number): string {
  return value || seriesPalette[index % seriesPalette.length]
}
