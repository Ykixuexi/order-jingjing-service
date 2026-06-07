// PostgreSQL 用户模型 — 基于 pg Pool 的查询封装
const { pgPool } = require('../config/db');
const bcrypt = require('bcryptjs');

const User = {
  /**
   * 创建用户（注册）
   * @param {string} username
   * @param {string} password 明文密码，内部 bcrypt 加密
   * @param {'customer'|'chef'} role
   * @returns {object} { id, username, role }
   */
  async create(username, password, role) {
    const hashed = await bcrypt.hash(password, 10);
    const result = await pgPool.query(
      `INSERT INTO users (username, password, role) VALUES ($1, $2, $3)
       RETURNING id, username, role, created_at`,
      [username, hashed, role]
    );
    return result.rows[0];
  },

  /**
   * 按用户名查找
   */
  async findByUsername(username) {
    const result = await pgPool.query(
      `SELECT * FROM users WHERE username = $1`,
      [username]
    );
    return result.rows[0] || null;
  },

  /**
   * 按 ID 查找
   */
  async findById(id) {
    const result = await pgPool.query(
      `SELECT id, username, role, created_at FROM users WHERE id = $1`,
      [id]
    );
    return result.rows[0] || null;
  },

  /**
   * 验证密码
   * @param {string} plain 明文
   * @param {string} hashed 密文
   * @returns {boolean}
   */
  async comparePassword(plain, hashed) {
    return bcrypt.compare(plain, hashed);
  },
};

module.exports = User;
