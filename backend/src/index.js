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
app.use(express.json());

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
const { broadcastNewOrder } = require('./websocket/handler');
setBroadcast(broadcastNewOrder);

// ============ 启动 ============
async function start() {
  // 初始化所有数据库连接
  await initAllDatabases();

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
