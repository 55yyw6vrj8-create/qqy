/**
 * TodoFlow 工程静态一致性校验（9 类检查）
 * 用法：node tools/verify.mjs
 * 退出码：0 全部通过；1 存在失败项
 */
import fs from 'node:fs'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..')
const BACKEND = path.join(ROOT, 'backend')
const FRONTEND = path.join(ROOT, 'frontend')

const failures = []
let checks = 0

function pass(name, detail) {
  checks++
  console.log(`  PASS  ${name}${detail ? '  ' + detail : ''}`)
}

function fail(name, detail) {
  checks++
  failures.push(name + ' :: ' + detail)
  console.log(`  FAIL  ${name}  ${detail}`)
}

function read(file) {
  return fs.readFileSync(file, 'utf8')
}

function exists(rel, base) {
  return fs.existsSync(path.join(base || ROOT, rel))
}

function walk(dir, filter, out = []) {
  if (!fs.existsSync(dir)) return out
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    const full = path.join(dir, entry.name)
    if (entry.isDirectory()) {
      if (entry.name === 'node_modules' || entry.name === 'target' || entry.name === 'dist') continue
      walk(full, filter, out)
    } else if (!filter || filter(full)) {
      out.push(full)
    }
  }
  return out
}

// ---------------------------------------------------------------- 1. 后端文件
console.log('\n[1] 后端工程结构')
const backendFiles = [
  'pom.xml',
  'src/main/resources/application.yml',
  'src/main/resources/sql/schema.sql',
  'src/main/java/com/todoflow/TodoFlowApplication.java',
  'src/main/java/com/todoflow/common/Result.java',
  'src/main/java/com/todoflow/common/PageResult.java',
  'src/main/java/com/todoflow/common/UserContext.java',
  'src/main/java/com/todoflow/common/BusinessException.java',
  'src/main/java/com/todoflow/common/GlobalExceptionHandler.java',
  'src/main/java/com/todoflow/config/DataInitializer.java',
  'src/main/java/com/todoflow/config/MyMetaObjectHandler.java',
  'src/main/java/com/todoflow/config/MybatisPlusConfig.java',
  'src/main/java/com/todoflow/config/WebMvcConfig.java',
  'src/main/java/com/todoflow/security/JwtUtil.java',
  'src/main/java/com/todoflow/security/AuthInterceptor.java',
  'src/main/java/com/todoflow/security/RequireRole.java',
  'src/main/java/com/todoflow/entity/User.java',
  'src/main/java/com/todoflow/entity/Category.java',
  'src/main/java/com/todoflow/entity/Todo.java',
  'src/main/java/com/todoflow/entity/Announcement.java',
  'src/main/java/com/todoflow/mapper/UserMapper.java',
  'src/main/java/com/todoflow/mapper/CategoryMapper.java',
  'src/main/java/com/todoflow/mapper/TodoMapper.java',
  'src/main/java/com/todoflow/mapper/AnnouncementMapper.java',
  'src/main/java/com/todoflow/service/AuthService.java',
  'src/main/java/com/todoflow/service/UserService.java',
  'src/main/java/com/todoflow/service/TodoService.java',
  'src/main/java/com/todoflow/service/CategoryService.java',
  'src/main/java/com/todoflow/service/StatsService.java',
  'src/main/java/com/todoflow/service/AnnouncementService.java',
  'src/main/java/com/todoflow/controller/AuthController.java',
  'src/main/java/com/todoflow/controller/UserController.java',
  'src/main/java/com/todoflow/controller/TodoController.java',
  'src/main/java/com/todoflow/controller/CategoryController.java',
  'src/main/java/com/todoflow/controller/StatsController.java',
  'src/main/java/com/todoflow/controller/AnnouncementController.java',
  'src/main/java/com/todoflow/controller/AdminController.java'
]
const missingBackend = backendFiles.filter((f) => !exists(f, BACKEND))
if (missingBackend.length === 0) {
  pass('后端核心文件齐全', `${backendFiles.length} 个`)
} else {
  fail('后端核心文件缺失', missingBackend.join(', '))
}

// ---------------------------------------------------------------- 2. 前端文件
console.log('\n[2] 前端工程结构')
const frontendFiles = [
  'index.html',
  'package.json',
  'tsconfig.json',
  'vite.config.ts',
  'src/main.ts',
  'src/App.vue',
  'src/env.d.ts',
  'src/types.ts',
  'src/api/http.ts',
  'src/api/index.ts',
  'src/router/index.ts',
  'src/stores/user.ts',
  'src/utils/format.ts',
  'src/styles/tokens.css',
  'src/styles/index.css',
  'src/components/EChart.vue',
  'src/layouts/MainLayout.vue',
  'src/views/Login.vue',
  'src/views/Register.vue',
  'src/views/NotFound.vue',
  'src/views/Dashboard.vue',
  'src/views/TodoList.vue',
  'src/views/CategoryManage.vue',
  'src/views/StatsBoard.vue',
  'src/views/Profile.vue',
  'src/views/admin/UserManage.vue',
  'src/views/admin/AnnouncementManage.vue'
]
const missingFrontend = frontendFiles.filter((f) => !exists(f, FRONTEND))
if (missingFrontend.length === 0) {
  pass('前端核心文件齐全', `${frontendFiles.length} 个`)
} else {
  fail('前端核心文件缺失', missingFrontend.join(', '))
}

// ---------------------------------------------------------------- 3. 接口路径
console.log('\n[3] 前后端接口路径一致性')
const controllerFiles = walk(path.join(BACKEND, 'src/main/java/com/todoflow/controller'), (f) =>
  f.endsWith('.java')
)

const backendRoutes = new Set()
for (const file of controllerFiles) {
  const src = read(file)
  const baseMatch = src.match(/@RequestMapping\("([^"]+)"\)/)
  const base = baseMatch ? baseMatch[1] : ''
  const methodRe = /@(Get|Post|Put|Patch|Delete)Mapping(?:\((?:"([^"]*)")?\))?/g
  let m
  while ((m = methodRe.exec(src)) !== null) {
    const sub = m[2] || ''
    backendRoutes.add((base + sub).replace(/\/$/, '') || base)
  }
}
pass('后端接口数量', `${backendRoutes.size} 个`)

const apiSrc = read(path.join(FRONTEND, 'src/api/index.ts'))
const frontendRoutes = new Set()
const callRe = /request\.(get|post|put|patch|del)(?:<[^>]*>)?\(\s*[`'"]([^`'"]+)[`'"]/g
let mm
while ((mm = callRe.exec(apiSrc)) !== null) {
  frontendRoutes.add('/' + mm[2].replace(/^\//, '').replace(/\$\{[^}]+\}/g, '{id}'))
}

const backendNorm = [...backendRoutes].map((r) => r.replace(/^\/api/, ''))
const unmatched = [...frontendRoutes].filter((r) => !backendNorm.some((b) => b === r))
if (unmatched.length === 0) {
  pass('前端调用的路径均能在后端找到', `${frontendRoutes.size} 个`)
} else {
  fail('前端存在后端未提供的路径', unmatched.join(', '))
}

// ---------------------------------------------------------------- 4. 统一响应
console.log('\n[4] 控制器统一响应结构')
const badReturn = []
for (const file of controllerFiles) {
  const src = read(file)
  const publicMethods = src.match(/public\s+(?!class)[\w<>, ]+\s+\w+\s*\([^)]*\)\s*\{/g) || []
  for (const method of publicMethods) {
    if (!method.includes('Result<')) badReturn.push(path.basename(file) + ': ' + method.split('(')[0])
  }
}
if (badReturn.length === 0) {
  pass('所有控制器方法返回 Result<T>')
} else {
  fail('存在非 Result 返回的接口', badReturn.join('; '))
}

// ---------------------------------------------------------------- 5. 权限注解
console.log('\n[5] 管理员接口权限注解')
const adminSrc = read(path.join(BACKEND, 'src/main/java/com/todoflow/controller/AdminController.java'))
if (/@RequireRole\("ADMIN"\)/.test(adminSrc) && adminSrc.includes('/api/admin')) {
  pass('AdminController 标注 @RequireRole("ADMIN")')
} else {
  fail('AdminController 缺少角色注解', '未找到 @RequireRole("ADMIN")')
}

// ---------------------------------------------------------------- 6. 实体与建表
console.log('\n[6] 实体类与建表脚本对应')
const schema = read(path.join(BACKEND, 'src/main/resources/sql/schema.sql'))
const entityDir = path.join(BACKEND, 'src/main/java/com/todoflow/entity')
const entityTable = new Map()
for (const file of walk(entityDir, (f) => f.endsWith('.java'))) {
  const src = read(file)
  const table = src.match(/@TableName\("([^"]+)"\)/)
  if (table) entityTable.set(path.basename(file), table[1])
}
const missingTables = [...entityTable.values()].filter((t) => !schema.includes('CREATE TABLE IF NOT EXISTS ' + t))
if (entityTable.size === 4 && missingTables.length === 0) {
  pass('4 个实体与建表脚本一一对应', [...entityTable.values()].join(', '))
} else {
  fail('实体与建表脚本不一致', '实体 ' + entityTable.size + ' 个，缺失表：' + missingTables.join(', '))
}

// ---------------------------------------------------------------- 7. 公共字段
console.log('\n[7] 逻辑删除与时间字段')
const tableRe = /CREATE TABLE IF NOT EXISTS (\w+) \(([\s\S]*?)\) ENGINE/g
const badTables = []
let t
while ((t = tableRe.exec(schema)) !== null) {
  const name = t[1]
  const body = t[2]
  for (const col of ['deleted', 'created_at', 'updated_at']) {
    if (!body.includes(col)) badTables.push(`${name}.${col}`)
  }
}
if (badTables.length === 0) {
  pass('4 张表均包含 deleted / created_at / updated_at')
} else {
  fail('公共字段缺失', badTables.join(', '))
}

// ---------------------------------------------------------------- 8. 路由与视图
console.log('\n[8] 路由引用的页面文件')
const routerSrc = read(path.join(FRONTEND, 'src/router/index.ts'))
const imports = [...routerSrc.matchAll(/import\('@\/([^']+)'\)/g)].map((m) => m[1])
const missingViews = imports.filter((p) => !exists('src/' + p, FRONTEND))
if (missingViews.length === 0) {
  pass('路由引用的视图全部存在', `${imports.length} 个`)
} else {
  fail('路由引用了不存在的视图', missingViews.join(', '))
}

// ---------------------------------------------------------------- 9. 硬编码地址
console.log('\n[9] 后端地址硬编码检查')
const frontendSources = walk(path.join(FRONTEND, 'src'), (f) => /\.(ts|vue|css)$/.test(f))
const hardcoded = frontendSources.filter((f) => {
  const src = read(f)
  return /127\.0\.0\.1:8080|localhost:8080/.test(src) && !f.includes('vite.config')
})
const viteConfig = read(path.join(FRONTEND, 'vite.config.ts'))
if (hardcoded.length === 0 && viteConfig.includes('127.0.0.1:8080')) {
  pass('代理地址只出现在 vite.config.ts，业务代码无硬编码')
} else {
  fail('业务代码出现硬编码后端地址', hardcoded.map((f) => path.relative(ROOT, f)).join(', '))
}

// ---------------------------------------------------------------- 汇总
console.log('\n' + '='.repeat(56))
console.log(`共 ${checks} 项检查，失败 ${failures.length} 项`)
if (failures.length > 0) {
  for (const f of failures) console.log('  - ' + f)
  process.exit(1)
}
console.log('全部通过：工程结构、接口路径、响应结构、权限、建表、路由、地址均一致')
