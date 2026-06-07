// 环境变量读取与校验
require('dotenv').config();

const required = ['DATABASE_URL', 'MYSQL_URL', 'MONGO_URI', 'JWT_SECRET'];
const missing = required.filter(k => !process.env[k]);

if (missing.length > 0) {
  console.error(`❌ 缺少环境变量: ${missing.join(', ')}`);
  console.error('请确认 .env 文件已配置，或 Railway 环境变量已设置');
  process.exit(1);
}

module.exports = {
  PORT: process.env.PORT || 3000,
  JWT_SECRET: process.env.JWT_SECRET,
  JWT_EXPIRES_IN: '7d',

  // PostgreSQL — 用户表
  DATABASE_URL: process.env.DATABASE_URL,

  // MySQL — 订单表
  MYSQL_URL: process.env.MYSQL_URL,

  // MongoDB — 菜品表
  MONGO_URI: process.env.MONGO_URI,

  // 厨师硬编码账号（可从环境变量覆盖）
  CHEF_USERNAME: process.env.CHEF_USERNAME || 'chef',
  CHEF_PASSWORD: process.env.CHEF_PASSWORD || 'chef123456',
};
