import { onBeforeUnmount, onMounted, ref, type Ref } from 'vue'

/**
 * 按窗口宽度决定便签墙的列数。
 * 不用 CSS multi-column：Chrome 在 break-inside: avoid + 子元素旋转时会把容器高度算短，
 * 便签会溢出到下面的分页条上，所以列数由 JS 决定、列内容由模板显式分发。
 */
export function useColumnCount(calc: (width: number) => number): Ref<number> {
  const count = ref(calc(typeof window === 'undefined' ? 1440 : window.innerWidth))

  function update(): void {
    count.value = calc(window.innerWidth)
  }

  onMounted(() => {
    update()
    window.addEventListener('resize', update)
  })

  onBeforeUnmount(() => {
    window.removeEventListener('resize', update)
  })

  return count
}

/** 行优先把条目分到各列，保证阅读顺序仍然是从上到下、从左到右 */
export function splitColumns<T>(items: T[], count: number): T[][] {
  const total = items.length
  const columns = Math.max(1, Math.min(count, total || 1))
  const result: T[][] = Array.from({ length: columns }, () => [])
  items.forEach((item, index) => {
    result[index % columns].push(item)
  })
  return result
}
