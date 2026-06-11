// MySQL 订单模型 — 基于 mysql2/promise 的查询封装
const { getMysqlPool } = require('../config/db');

const Order = {
  /**
   * 创建订单
   * @param {number} userId
   * @param {Array<{dishId:string, name:string, price:number, quantity:number}>} items
   * @param {number} totalPrice
   * @returns {object} 插入结果
   */
  async create(userId, items, totalPrice, note = '') {
    const pool = await getMysqlPool();
    const [result] = await pool.execute(
      `INSERT INTO orders (user_id, items, total_price, status, note) VALUES (?, ?, ?, 'pending', ?)`,
      [userId, JSON.stringify(items), totalPrice, note]
    );
    return { id: result.insertId, userId, items, totalPrice, status: 'pending', note };
  },

  /**
   * 按用户 ID 查询订单（顾客查看自己的订单）
   */
  async findByUserId(userId) {
    const pool = await getMysqlPool();
    const [rows] = await pool.execute(
      `SELECT * FROM orders WHERE user_id = ? ORDER BY created_at DESC`,
      [userId]
    );
    return rows.map(parseOrder);
  },

  /**
   * 查询所有订单（厨师查看）
   */
  async findAll() {
    const pool = await getMysqlPool();
    const [rows] = await pool.execute(
      `SELECT * FROM orders ORDER BY created_at DESC`
    );
    return rows.map(parseOrder);
  },

  /**
   * 更新订单状态
   * @param {number} orderId
   * @param {'pending'|'completed'} status
   */
  async updateStatus(orderId, status) {
    const pool = await getMysqlPool();
    await pool.execute(
      `UPDATE orders SET status = ? WHERE id = ?`,
      [status, orderId]
    );
    // 返回更新后的订单
    const [rows] = await pool.execute(
      `SELECT * FROM orders WHERE id = ?`,
      [orderId]
    );
    return rows.length ? parseOrder(rows[0]) : null;
  },

  /**
   * 按 ID 查询订单
   */
  async findById(orderId) {
    const pool = await getMysqlPool();
    const [rows] = await pool.execute(
      `SELECT * FROM orders WHERE id = ?`,
      [orderId]
    );
    return rows.length ? parseOrder(rows[0]) : null;
  },
};

// 将 MySQL row 转为标准格式（解析 JSON items）
function parseOrder(row) {
  return {
    id: row.id,
    userId: row.user_id,
    items: typeof row.items === 'string' ? JSON.parse(row.items) : row.items,
    totalPrice: parseFloat(row.total_price),
    status: row.status,
    note: row.note || '',
    createdAt: row.created_at,
    updatedAt: row.updated_at,
  };
}

module.exports = Order;
