import { fileURLToPath, URL } from 'node:url'
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  },
  server: {
    // Windows 下 Vite 默认只监听 IPv6 回环 ::1，这里固定 IPv4，避免 127.0.0.1 打不开
    host: '127.0.0.1',
    port: 5173,
    strictPort: true,
    watch: {
      // 代码编辑器保存时的临时目录/临时文件不参与热更新监听，避免 Windows 上 EBUSY 崩溃
      ignored: ['**/.*tmpdir*/**', '**/.*.tmp']
    },
    proxy: {
      '/api': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: true
      }
    }
  }
})
