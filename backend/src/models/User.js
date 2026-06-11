const { getMysqlPool } = require('../config/db');
const bcrypt = require('bcryptjs');

const User = {
  async create(username, password, role) {
    const hashed = await bcrypt.hash(password, 10);
    const pool = await getMysqlPool();
    const [result] = await pool.execute(
      `INSERT INTO users (username, password, role) VALUES (?, ?, ?)`,
      [username, hashed, role]
    );
    return { id: result.insertId, username, role };
  },

  async findByUsername(username) {
    const pool = await getMysqlPool();
    const [rows] = await pool.execute(`SELECT * FROM users WHERE username = ?`, [username]);
    return rows[0] || null;
  },

  async findById(id) {
    const pool = await getMysqlPool();
    const [rows] = await pool.execute(`SELECT id, username, role, created_at FROM users WHERE id = ?`, [id]);
    return rows[0] || null;
  },

  async comparePassword(plain, hashed) {
    return bcrypt.compare(plain, hashed);
  },
};

module.exports = User;
