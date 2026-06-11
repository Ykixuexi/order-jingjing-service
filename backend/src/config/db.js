const mysql = require('mysql2/promise');
const mongoose = require('mongoose');
const env = require('./env');

// ========== MySQL — 用户表 + 订单表 ==========
let mysqlPool = null;

async function getMysqlPool() {
  if (mysqlPool) return mysqlPool;
  mysqlPool = mysql.createPool({
    uri: env.MYSQL_URL,
    waitForConnections: true,
    connectionLimit: 10,
  });
  return mysqlPool;
}

async function initMysql() {
  const pool = await getMysqlPool();
  // 用户表
  await pool.execute(`
    CREATE TABLE IF NOT EXISTS users (
      id          INT AUTO_INCREMENT PRIMARY KEY,
      username    VARCHAR(50)  NOT NULL UNIQUE,
      password    VARCHAR(255) NOT NULL,
      role        VARCHAR(10)  NOT NULL DEFAULT 'customer',
      created_at  DATETIME     DEFAULT CURRENT_TIMESTAMP
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
  `);
  // 订单表
  await pool.execute(`
    CREATE TABLE IF NOT EXISTS orders (
      id          INT AUTO_INCREMENT PRIMARY KEY,
      user_id     INT          NOT NULL,
      items       JSON         NOT NULL,
      total_price DECIMAL(10,2) NOT NULL,
      status      VARCHAR(20)  NOT NULL DEFAULT 'pending',
      created_at  DATETIME     DEFAULT CURRENT_TIMESTAMP,
      updated_at  DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
      INDEX idx_user_id (user_id),
      INDEX idx_status (status)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
  `);
  try { await pool.execute(`ALTER TABLE orders ADD COLUMN note VARCHAR(200) DEFAULT '' AFTER status`); } catch (_) {}
  console.log('✅ MySQL 用户表 + 订单表就绪');
}

// ========== MongoDB — 菜品表 ==========
async function initMongo() {
  await mongoose.connect(env.MONGO_URI);
  console.log('✅ MongoDB 连接成功');
}

async function initAllDatabases() {
  try { await initMysql(); } catch (e) { console.error('❌ MySQL:', e.message); }
  try { await initMongo(); } catch (e) { console.error('❌ MongoDB:', e.message); }
}

module.exports = { getMysqlPool, initAllDatabases };
