/**
 * 附录 E 黑盒测试用例的自动化执行脚本
 * 逐个调用 HTTP 接口，记录统一响应体中的业务码（code 字段）
 * 用法：node test_cases.mjs [baseUrl] [outJson]
 */
const BASE = process.argv[2] || 'http://127.0.0.1:8080/api'
const OUT = process.argv[3] || 'test_result.json'

const results = []

async function call(method, path, { token, body, query } = {}) {
  let url = BASE + path
  if (query) {
    const qs = new URLSearchParams()
    Object.entries(query).forEach(([k, v]) => {
      if (v !== undefined && v !== null && v !== '') qs.set(k, String(v))
    })
    const s = qs.toString()
    if (s) url += '?' + s
  }
  const headers = { 'Content-Type': 'application/json' }
  if (token) headers.Authorization = 'Bearer ' + token
  const res = await fetch(url, {
    method,
    headers,
    body: body === undefined ? undefined : JSON.stringify(body)
  })
  const text = await res.text()
  let json = null
  try {
    json = JSON.parse(text)
  } catch {
    json = { raw: text }
  }
  return { http: res.status, code: json?.code ?? null, message: json?.message ?? '', data: json?.data }
}

function record(id, scene, expected, r) {
  const actual = r.code
  results.push({
    id,
    scene,
    expected,
    actual,
    http: r.http,
    message: r.message,
    pass: actual === expected
  })
  console.log(
    `${id} ${scene} 期望=${expected} 实际=${actual} ${actual === expected ? 'PASS' : 'FAIL(' + r.message + ')'}`
  )
}

async function main() {
  const stamp = Date.now().toString().slice(-6)

  // T-01 注册新用户
  const newUser = { username: 'case_t01_' + stamp, password: 'case123456', nickname: '用例账号', email: 'case@todoflow.dev' }
  record('T-01', '注册新用户（合法参数）', 200, await call('POST', '/auth/register', { body: newUser }))

  // T-02 注册重复用户名
  record('T-02', '注册重复用户名', 400, await call('POST', '/auth/register', { body: { ...newUser } }))

  // T-03 用户名长度不足
  record('T-03', '注册用户名长度不足（2 位）', 400,
    await call('POST', '/auth/register', { body: { username: 'ab', password: 'abc123456' } }))

  // T-04 密码长度不足
  record('T-04', '注册密码长度不足（5 位）', 400,
    await call('POST', '/auth/register', { body: { username: 'case_t04_' + stamp, password: '12345' } }))

  // T-05 邮箱格式非法
  record('T-05', '注册邮箱格式非法', 400,
    await call('POST', '/auth/register', { body: { username: 'case_t05_' + stamp, password: 'abc123456', email: 'not-an-email' } }))

  // T-06 正确登录
  const demoLogin = await call('POST', '/auth/login', { body: { username: 'demo', password: 'demo123' } })
  record('T-06', '正确账号密码登录', 200, demoLogin)
  const demoToken = demoLogin.data?.token

  // T-07 密码错误
  record('T-07', '密码错误登录', 400, await call('POST', '/auth/login', { body: { username: 'demo', password: 'wrong123' } }))

  // T-08 被禁用账号登录：先建号，再用管理员禁用，然后登录
  const busy = { username: 'case_t08_' + stamp, password: 'abc123456' }
  await call('POST', '/auth/register', { body: busy })
  const adminLogin = await call('POST', '/auth/login', { body: { username: 'admin', password: 'admin123' } })
  const adminToken = adminLogin.data?.token
  const userPage = await call('GET', '/admin/users', { token: adminToken, query: { keyword: busy.username, page: 1, size: 10 } })
  const busyId = userPage.data?.records?.[0]?.id
  await call('PUT', `/admin/users/${busyId}/status`, { token: adminToken, query: { status: 0 } })
  record('T-08', '被禁用账号登录', 403, await call('POST', '/auth/login', { body: busy }))

  // T-09 不带令牌
  record('T-09', '不带令牌访问待办列表', 401, await call('GET', '/todos', { query: { page: 1, size: 10 } }))

  // T-10 无效令牌
  record('T-10', '携带非法令牌访问待办列表', 401,
    await call('GET', '/todos', { token: 'abc.def.ghi', query: { page: 1, size: 10 } }))

  // T-11 新建待办
  const created = await call('POST', '/todos', {
    token: demoToken,
    body: { title: '用例新建待办 ' + stamp, priority: 'HIGH', content: '黑盒测试创建' }
  })
  record('T-11', '新建待办（合法参数）', 200, created)
  const todoId = created.data?.id

  // T-12 标题为空
  record('T-12', '新建待办标题为空', 400,
    await call('POST', '/todos', { token: demoToken, body: { title: '', priority: 'HIGH' } }))

  // T-13 标题超长
  record('T-13', '新建待办标题超长（101 字）', 400,
    await call('POST', '/todos', { token: demoToken, body: { title: '待'.repeat(101), priority: 'HIGH' } }))

  // T-14 优先级非法
  record('T-14', '新建待办优先级非法值', 400,
    await call('POST', '/todos', { token: demoToken, body: { title: '优先级非法用例', priority: 'URGENT' } }))

  // T-15 引用他人分类：管理员建一个分类，demo 用它新建待办
  const adminCat = await call('POST', '/categories', { token: adminToken, body: { name: '管理员分类 ' + stamp } })
  record('T-15', '新建待办引用他人分类', 400,
    await call('POST', '/todos', { token: demoToken, body: { title: '引用他人分类', categoryId: adminCat.data?.id } }))

  // T-16 置为 DONE
  record('T-16', '待办状态置为 DONE', 200,
    await call('PATCH', `/todos/${todoId}/status`, { token: demoToken, query: { status: 'DONE' } }))

  // T-17 撤销为 TODO
  record('T-17', '已完成待办撤销为 TODO', 200,
    await call('PATCH', `/todos/${todoId}/status`, { token: demoToken, query: { status: 'TODO' } }))

  // T-18 状态非法
  record('T-18', '待办状态传入非法值', 400,
    await call('PATCH', `/todos/${todoId}/status`, { token: demoToken, query: { status: 'FINISHED' } }))

  // T-19 条件分页
  record('T-19', '条件分页查询（状态+分类+关键词）', 200,
    await call('GET', '/todos', { token: demoToken, query: { page: 1, size: 10, status: 'DONE', keyword: '交付' } }))

  // T-20 删除后查询
  await call('DELETE', `/todos/${todoId}`, { token: demoToken })
  record('T-20', '删除待办后再次查询该记录', 404,
    await call('GET', `/todos/${todoId}`, { token: demoToken }))

  // T-21 新建分类
  const cat = await call('POST', '/categories', { token: demoToken, body: { name: '用例分类 ' + stamp, color: '#5B8FF9' } })
  record('T-21', '新建分类（合法参数）', 200, cat)
  const catId = cat.data?.id

  // T-22 同名分类
  record('T-22', '新建同名分类', 400,
    await call('POST', '/categories', { token: demoToken, body: { name: '用例分类 ' + stamp } }))

  // T-23 删除仍有未完成待办的分类
  await call('POST', '/todos', { token: demoToken, body: { title: '未完成待办 ' + stamp, categoryId: catId } })
  record('T-23', '删除仍有未完成待办的分类', 400,
    await call('DELETE', `/categories/${catId}`, { token: demoToken }))

  // T-24 删除只剩已完成待办的分类：把该分类下待办全部完成再删
  const page = await call('GET', '/todos', { token: demoToken, query: { page: 1, size: 50, categoryId: catId } })
  for (const item of page.data?.records || []) {
    await call('PATCH', `/todos/${item.id}/status`, { token: demoToken, query: { status: 'DONE' } })
  }
  record('T-24', '删除只剩已完成待办的分类', 200,
    await call('DELETE', `/categories/${catId}`, { token: demoToken }))

  // T-25 普通用户访问管理接口
  record('T-25', '普通用户访问 /api/admin/users', 403,
    await call('GET', '/admin/users', { token: demoToken, query: { page: 1, size: 5 } }))

  // T-26 读取他人待办详情：管理员建一条待办
  const adminTodo = await call('POST', '/todos', { token: adminToken, body: { title: '管理员待办 ' + stamp } })
  record('T-26', '普通用户读取他人待办详情', 403,
    await call('GET', `/todos/${adminTodo.data?.id}`, { token: demoToken }))

  // T-27 修改他人待办状态
  record('T-27', '普通用户修改他人待办状态', 403,
    await call('PATCH', `/todos/${adminTodo.data?.id}/status`, { token: demoToken, query: { status: 'DONE' } }))

  // T-28 请求不存在的待办
  record('T-28', '请求不存在的待办 id', 404,
    await call('GET', '/todos/99999999', { token: demoToken }))

  const passed = results.filter((r) => r.pass).length
  const summary = {
    total: results.length,
    passed,
    failed: results.length - passed,
    ranAt: new Date().toISOString(),
    base: BASE,
    results
  }
  const fs = await import('node:fs')
  fs.writeFileSync(OUT, JSON.stringify(summary, null, 2), 'utf8')
  console.log(`\n通过 ${passed}/${results.length}，结果已写入 ${OUT}`)
}

main().catch((e) => {
  console.error('测试脚本异常：', e)
  process.exit(1)
})
