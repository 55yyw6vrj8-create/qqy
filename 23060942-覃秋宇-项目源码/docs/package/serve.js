/**
 * TodoFlow 前端静态服务器（零依赖，仅需 Node.js）
 *
 * 作用：
 *   1. 托管构建好的前端页面（./前端网页 目录）
 *   2. 把 /api 开头的请求代理到后端 http://127.0.0.1:8080
 *   3. 支持前端路由的 history 模式回退
 *
 * 用法：node serve.js [端口]     默认 5174
 */
const http = require('http');
const fs = require('fs');
const path = require('path');

const PORT = Number(process.argv[2] || 5174);
const ROOT = path.join(__dirname, '前端网页');
const BACKEND = { host: '127.0.0.1', port: 8080 };

const MIME = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'application/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.svg': 'image/svg+xml',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.ico': 'image/x-icon',
  '.woff': 'font/woff',
  '.woff2': 'font/woff2',
  '.ttf': 'font/ttf',
  '.map': 'application/json'
};

function sendFile(res, filePath) {
  fs.readFile(filePath, (err, data) => {
    if (err) {
      res.writeHead(404, { 'Content-Type': 'text/plain; charset=utf-8' });
      res.end('404 未找到：' + path.basename(filePath));
      return;
    }
    res.writeHead(200, {
      'Content-Type': MIME[path.extname(filePath).toLowerCase()] || 'application/octet-stream'
    });
    res.end(data);
  });
}

function proxy(req, res) {
  const options = {
    host: BACKEND.host,
    port: BACKEND.port,
    path: req.url,
    method: req.method,
    headers: Object.assign({}, req.headers, { host: BACKEND.host + ':' + BACKEND.port })
  };
  const up = http.request(options, (upRes) => {
    res.writeHead(upRes.statusCode, upRes.headers);
    upRes.pipe(res);
  });
  up.on('error', (e) => {
    res.writeHead(502, { 'Content-Type': 'application/json; charset=utf-8' });
    res.end(JSON.stringify({ code: 502, message: '后端未启动或端口不通：' + e.message }));
  });
  req.pipe(up);
}

http
  .createServer((req, res) => {
    const url = decodeURIComponent(req.url.split('?')[0]);

    if (url.startsWith('/api')) {
      proxy(req, res);
      return;
    }

    if (url === '/' || !path.extname(url)) {
      const candidate = path.join(ROOT, url);
      if (fs.existsSync(candidate) && fs.statSync(candidate).isFile()) {
        sendFile(res, candidate);
        return;
      }
      sendFile(res, path.join(ROOT, 'index.html'));
      return;
    }
    sendFile(res, path.join(ROOT, url));
  })
  .listen(PORT, '127.0.0.1', () => {
    console.log('');
    console.log('  TodoFlow 前端已启动');
    console.log('  浏览器访问： http://localhost:' + PORT);
    console.log('  接口代理：   /api  ->  http://' + BACKEND.host + ':' + BACKEND.port);
    console.log('  关闭窗口或按 Ctrl+C 停止');
    console.log('');
  });
