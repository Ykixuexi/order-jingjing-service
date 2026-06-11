const { Pool } = require('pg');
const mysql = require('mysql2/promise');
const mongoose = require('mongoose');
const env = require('./env');

// ========== PostgreSQL — 用户表 ==========
const pgPool = new Pool({
  connectionString: env.DATABASE_URL,
  max: 10,
  idleTimeoutMillis: 30000,
});

pgPool.on('error', (err) => {
  console.error('❌ PostgreSQL 连接池异常:', err.message);
});

// 初始化 PostgreSQL 表结构
async function initPostgres() {
  const client = await pgPool.connect();
  try {
    await client.query(`
      CREATE TABLE IF NOT EXISTS users (
        id          SERIAL PRIMARY KEY,
        username    VARCHAR(50)  NOT NULL UNIQUE,
        password    VARCHAR(255) NOT NULL,
        role        VARCHAR(10)  NOT NULL CHECK (role IN ('customer', 'chef')),
        created_at  TIMESTAMP DEFAULT NOW()
      );
    `);
    console.log('✅ PostgreSQL 用户表就绪');
  } finally {
    client.release();
  }
}

// ========== MySQL — 订单表 ==========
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
  await pool.execute(`
    CREATE TABLE IF NOT EXISTS orders (
      id          INT AUTO_INCREMENT PRIMARY KEY,
      user_id     INT          NOT NULL,
      items       JSON         NOT NULL COMMENT '订单菜品列表 [{dishId, name, price, quantity}]',
      total_price DECIMAL(10,2) NOT NULL,
      status      VARCHAR(20)  NOT NULL DEFAULT 'pending' COMMENT 'pending | completed',
      created_at  DATETIME     DEFAULT CURRENT_TIMESTAMP,
      updated_at  DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
      INDEX idx_user_id (user_id),
      INDEX idx_status (status),
      INDEX idx_created_at (created_at)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
  `);
  // 添加 note 列（如果不存在）
  try {
    await pool.execute(`ALTER TABLE orders ADD COLUMN note VARCHAR(200) DEFAULT '' AFTER status`);
  } catch (_) { /* 列已存在则忽略 */ }
  console.log('✅ MySQL 订单表就绪');
}

// ========== MongoDB — 菜品表 ==========
async function initMongo() {
  await mongoose.connect(env.MONGO_URI, {
    // Mongoose 7+ 不再需要 useNewUrlParser / useUnifiedTopology
  });
  console.log('✅ MongoDB 连接成功');
}

// ========== 一键初始化所有数据库 ==========
async function initAllDatabases() {
  try {
    await initPostgres();
  } catch (e) {
    console.error('❌ PostgreSQL 初始化失败:', e.message);
  }
  try {
    await initMysql();
  } catch (e) {
    console.error('❌ MySQL 初始化失败:', e.message);
  }
  try {
    await initMongo();
  } catch (e) {
    console.error('❌ MongoDB 初始化失败:', e.message);
  }
}

module.exports = {
  pgPool,
  getMysqlPool,
  initAllDatabases,
};
