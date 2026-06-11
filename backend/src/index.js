// ============================================================
//  安卓点菜系统 — 后端入口
//  Express + WebSocket 一体化服务
// ============================================================
const express = require('express');
const http = require('http');
const cors = require('cors');

const env = require('./config/env');
const { initAllDatabases } = require('./config/db');
const errorHandler = require('./middleware/errorHandler');
const { setupWebSocket } = require('./websocket/handler');
const { setBroadcast } = require('./routes/orders');

// 路由
const authRoutes = require('./routes/auth');
const dishRoutes = require('./routes/dishes');
const { router: orderRoutes } = require('./routes/orders');

// ============ Express 初始化 ============
const app = express();

app.use(cors());
app.use(express.json({ limit: '50mb' }));  // 支持 base64 图片上传

// 健康检查
app.get('/api/health', (_req, res) => {
  res.json({
    code: 0,
    message: 'ok',
    data: {
      status: 'running',
      timestamp: new Date().toISOString(),
      chefOnline: require('./websocket/handler').getOnlineChefCount(),
    },
  });
});

// 图片上传 + 静态文件服务
const path = require('path');
const fs = require('fs');
const uploadsDir = path.join(__dirname, '..', 'uploads');
if (!fs.existsSync(uploadsDir)) fs.mkdirSync(uploadsDir);
app.use('/uploads', express.static(uploadsDir));

app.post('/api/upload', (req, res) => {
  try {
    const { image } = req.body;
    if (!image) return res.json({ code: -1, message: '缺少图片数据', data: null });
    // base64 → 文件
    const matches = image.match(/^data:image\/(\w+);base64,(.+)$/);
    const ext = matches ? matches[1] : 'jpg';
    const data = matches ? matches[2] : image;
    const filename = `${Date.now()}.${ext}`;
    fs.writeFileSync(path.join(uploadsDir, filename), Buffer.from(data, 'base64'));
    const url = `/uploads/${filename}`;
    res.json({ code: 0, message: 'ok', data: { url } });
  } catch (e) {
    res.json({ code: -1, message: e.message, data: null });
  }
});

// 挂载路由
app.use('/api/auth', authRoutes);
app.use('/api/dishes', dishRoutes);
app.use('/api/orders', orderRoutes);

// 404
app.use((_req, res) => {
  res.status(404).json({ code: -1, message: '接口不存在', data: null });
});

// 全局错误处理（必须放在路由之后）
app.use(errorHandler);

// ============ HTTP Server + WebSocket ============
const server = http.createServer(app);

// 初始化 WebSocket
setupWebSocket(server);

// 将广播函数注入订单路由
const { broadcastNewOrder, broadcastOrderStatus } = require('./websocket/handler');
setBroadcast(broadcastNewOrder, broadcastOrderStatus);

// ============ 启动 ============
async function start() {
  // 初始化所有数据库连接
  await initAllDatabases();

  // 自动创建厨师账号（如果不存在）
  const User = require('./models/User');
  const existingChef = await User.findByUsername(env.CHEF_USERNAME);
  if (!existingChef) {
    await User.create(env.CHEF_USERNAME, env.CHEF_PASSWORD, 'chef');
    console.log(`👨‍🍳 厨师账号已创建: ${env.CHEF_USERNAME}`);
  }

  server.listen(env.PORT, () => {
    console.log('═══════════════════════════════════════');
    console.log(`🍽️  点菜系统后端已启动`);
    console.log(`   HTTP:      http://0.0.0.0:${env.PORT}`);
    console.log(`   WebSocket: ws://0.0.0.0:${env.PORT}/ws`);
    console.log(`   厨师账号:  ${env.CHEF_USERNAME} / ${env.CHEF_PASSWORD}`);
    console.log('═══════════════════════════════════════');
  });
}

start().catch((err) => {
  console.error('❌ 启动失败:', err);
  process.exit(1);
});
