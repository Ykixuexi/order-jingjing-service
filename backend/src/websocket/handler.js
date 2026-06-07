// WebSocket 连接管理 + 实时通知
const WebSocket = require('ws');

// 存储所有已认证的厨师 WebSocket 连接
// Map<ws, { userId, username }>
const chefClients = new Map();

/**
 * 将 WebSocket 升级请求挂到 HTTP Server 上
 * 消息格式: JSON { type: "auth", token: "..." }
 * 厨师端连接后需发送 auth 消息验证身份
 */
function setupWebSocket(server) {
  const wss = new WebSocket.Server({ server, path: '/ws' });

  wss.on('connection', (ws, req) => {
    console.log(`🔌 WebSocket 新连接: ${req.socket.remoteAddress}`);

    let authenticated = false;
    let userInfo = null;

    ws.on('message', (raw) => {
      try {
        const msg = JSON.parse(raw.toString());

        // 认证消息
        if (msg.type === 'auth') {
          const jwt = require('jsonwebtoken');
          const env = require('../config/env');
          try {
            const decoded = jwt.verify(msg.token, env.JWT_SECRET);
            if (decoded.role !== 'chef') {
              ws.send(JSON.stringify({ type: 'error', message: '仅厨师可连接 WebSocket' }));
              ws.close();
              return;
            }
            authenticated = true;
            userInfo = { id: decoded.id, username: decoded.username };
            chefClients.set(ws, userInfo);
            ws.send(JSON.stringify({ type: 'auth_ok', message: '认证成功，等待新订单...' }));
            console.log(`✅ 厨师 ${userInfo.username} WebSocket 已认证`);
          } catch (err) {
            ws.send(JSON.stringify({ type: 'error', message: 'Token 无效' }));
            ws.close();
          }
          return;
        }

        // 其他消息忽略（或可扩展心跳）
        if (msg.type === 'ping') {
          ws.send(JSON.stringify({ type: 'pong' }));
        }
      } catch (_) {
        // 非 JSON 消息忽略
      }
    });

    ws.on('close', () => {
      chefClients.delete(ws);
      console.log(`🔌 WebSocket 断开: ${userInfo?.username || '未认证'}`);
    });

    ws.on('error', (err) => {
      console.error('WebSocket 错误:', err.message);
      chefClients.delete(ws);
    });

    // 10 秒内未认证则断开
    setTimeout(() => {
      if (!authenticated) {
        ws.send(JSON.stringify({ type: 'error', message: '认证超时' }));
        ws.close();
      }
    }, 10000);
  });

  console.log('✅ WebSocket 服务已启动 (path: /ws)');
  return wss;
}

/**
 * 广播新订单给所有已连接的厨师
 * @param {object} order 订单对象
 */
function broadcastNewOrder(order) {
  const payload = JSON.stringify({
    type: 'new_order',
    message: `🔔 新订单 #${order.id} — ¥${order.totalPrice}`,
    order,
  });

  let sent = 0;
  for (const [ws] of chefClients) {
    if (ws.readyState === WebSocket.OPEN) {
      ws.send(payload);
      sent++;
    }
  }
  console.log(`📢 新订单 #${order.id} 已推送给 ${sent} 位厨师`);
}

/**
 * 获取当前在线厨师数
 */
function getOnlineChefCount() {
  return chefClients.size;
}

module.exports = { setupWebSocket, broadcastNewOrder, getOnlineChefCount };
