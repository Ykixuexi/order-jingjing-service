require('dotenv').config();

const required = ['MYSQL_URL', 'MONGO_URI', 'JWT_SECRET'];
const missing = required.filter(k => !process.env[k]);

if (missing.length > 0) {
  console.error(`❌ 缺少环境变量: ${missing.join(', ')}`);
  process.exit(1);
}

module.exports = {
  PORT: process.env.PORT || 3000,
  JWT_SECRET: process.env.JWT_SECRET,
  JWT_EXPIRES_IN: '7d',
  MYSQL_URL: process.env.MYSQL_URL,
  MONGO_URI: process.env.MONGO_URI,
  CHEF_USERNAME: process.env.CHEF_USERNAME || 'chef',
  CHEF_PASSWORD: process.env.CHEF_PASSWORD || 'chef123456',
};
