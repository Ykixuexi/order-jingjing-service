const router = require('express').Router();
const Order = require('../models/Order');
const Dish = require('../models/Dish');
const { authRequired, chefOnly } = require('../middleware/auth');
const { success, fail } = require('../utils/response');

// 获取 WebSocket 广播函数（由 index.js 注入）
let broadcastNewOrder = null;
let broadcastOrderStatus = null;
function setBroadcast(newOrderFn, statusFn) {
  broadcastNewOrder = newOrderFn;
  broadcastOrderStatus = statusFn;
}

// ==================== POST /api/orders ====================
// 顾客下单
router.post('/', authRequired, async (req, res, next) => {
  try {
    if (req.user.role !== 'customer') {
      return fail(res, '仅顾客可下单', 403);
    }

    const { items, note } = req.body;  // [{dishId, quantity}] + note
    if (!items || !Array.isArray(items) || items.length === 0) {
      return fail(res, '订单菜品不能为空', 400);
    }

    // 从 MongoDB 查询菜品信息，计算总价
    let totalPrice = 0;
    const orderItems = [];

    for (const item of items) {
      const dish = await Dish.findById(item.dishId);
      if (!dish) {
        return fail(res, `菜品 ${item.dishId} 不存在`, 404);
      }
      if (!dish.available) {
        return fail(res, `菜品 "${dish.name}" 已下架`, 400);
      }
      const qty = item.quantity || 1;
      orderItems.push({
        dishId: dish._id.toString(),
        name: dish.name,
        price: dish.price,
        quantity: qty,
      });
      totalPrice += dish.price * qty;
    }

    // 写入 MySQL
    const order = await Order.create(req.user.id, orderItems, totalPrice, note || '');
    const fullOrder = await Order.findById(order.id);

    // 通过 WebSocket 通知厨师端
    if (broadcastNewOrder) {
      broadcastNewOrder(fullOrder);
    }

    return success(res, fullOrder, '下单成功', 201);
  } catch (err) {
    next(err);
  }
});

// ==================== GET /api/orders ====================
// 查询订单：顾客看自己的，厨师看全部
router.get('/', authRequired, async (req, res, next) => {
  try {
    if (req.user.role === 'chef') {
      const orders = await Order.findAll();
      return success(res, orders);
    }
    const orders = await Order.findByUserId(req.user.id);
    return success(res, orders);
  } catch (err) {
    next(err);
  }
});

// ==================== GET /api/orders/:id ====================
// 查看单个订单
router.get('/:id', authRequired, async (req, res, next) => {
  try {
    const order = await Order.findById(req.params.id);
    if (!order) {
      return fail(res, '订单不存在', 404);
    }
    // 顾客只能看自己的订单
    if (req.user.role === 'customer' && order.userId !== req.user.id) {
      return fail(res, '无权查看此订单', 403);
    }
    return success(res, order);
  } catch (err) {
    next(err);
  }
});

// ==================== PATCH /api/orders/:id/status ====================
// 厨师修改订单状态
router.patch('/:id/status', authRequired, chefOnly, async (req, res, next) => {
  try {
    const { status } = req.body;
    if (!['pending', 'completed'].includes(status)) {
      return fail(res, '状态只能是 pending 或 completed', 400);
    }
    const order = await Order.updateStatus(req.params.id, status);
    if (!order) {
      return fail(res, '订单不存在', 404);
    }
    // 通知顾客和厨师
    if (broadcastOrderStatus) {
      broadcastOrderStatus(order, order.userId);
    }
    return success(res, order, '订单状态已更新');
  } catch (err) {
    next(err);
  }
});

module.exports = { router, setBroadcast };
