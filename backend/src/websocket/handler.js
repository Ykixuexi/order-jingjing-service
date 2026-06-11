// WebSocket 双向连接管理
const WebSocket = require('ws');
const jwt = require('jsonwebtoken');
const env = require('../config/env');

// chefClients: 厨师连接  |  customerClients: 顾客连接 (key=userId)
const chefClients = new Map();
const customerClients = new Map();

function setupWebSocket(server) {
  const wss = new WebSocket.Server({ server, path: '/ws' });

  wss.on('connection', (ws, req) => {
    console.log(`🔌 WebSocket 新连接: ${req.socket.remoteAddress}`);

    let authenticated = false;
    let userInfo = null;

    ws.on('message', (raw) => {
      try {
        const msg = JSON.parse(raw.toString());

        if (msg.type === 'auth') {
          try {
            const decoded = jwt.verify(msg.token, env.JWT_SECRET);
            authenticated = true;
            userInfo = { id: decoded.id, username: decoded.username, role: decoded.role };

            if (decoded.role === 'chef') {
              chefClients.set(ws, userInfo);
            } else {
              customerClients.set(decoded.id, ws);
            }

            ws.send(JSON.stringify({ type: 'auth_ok', message: '连接成功' }));
            console.log(`✅ ${decoded.role} ${userInfo.username} WebSocket 已认证`);
          } catch (err) {
            ws.send(JSON.stringify({ type: 'error', message: 'Token 无效' }));
            ws.close();
          }
          return;
        }

        if (msg.type === 'ping') {
          ws.send(JSON.stringify({ type: 'pong' }));
        }
      } catch (_) {}
    });

    ws.on('close', () => {
      chefClients.delete(ws);
      if (userInfo) customerClients.delete(userInfo.id);
      console.log(`🔌 WebSocket 断开: ${userInfo?.username || '未认证'}`);
    });

    ws.on('error', (err) => {
      chefClients.delete(ws);
      if (userInfo) customerClients.delete(userInfo.id);
    });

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

function broadcastNewOrder(order) {
  const payload = JSON.stringify({ type: 'new_order', message: `新订单 #${order.id} — ¥${order.totalPrice}`, order });
  let sent = 0;
  for (const [ws] of chefClients) {
    if (ws.readyState === WebSocket.OPEN) { ws.send(payload); sent++; }
  }
  console.log(`📢 新订单 #${order.id} → ${sent} 位厨师`);
}

function broadcastOrderStatus(order, targetUserId) {
  const payload = JSON.stringify({ type: 'order_updated', message: `订单 #${order.id} ${order.status === 'completed' ? '已完成' : '已更新'}`, order });
  // 仅通知顾客，不通知厨师（厨师自己操作的）
  const customerWs = customerClients.get(targetUserId);
  if (customerWs && customerWs.readyState === WebSocket.OPEN) {
    customerWs.send(payload);
  }
}

function getOnlineChefCount() { return chefClients.size; }

module.exports = { setupWebSocket, broadcastNewOrder, broadcastOrderStatus, getOnlineChefCount };
