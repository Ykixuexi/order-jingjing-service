// JWT 鉴权中间件
const jwt = require('jsonwebtoken');
const env = require('../config/env');
const { fail } = require('../utils/response');

/**
 * 必须登录 — 解析 token，将 user 注入 req.user
 */
function authRequired(req, res, next) {
  const header = req.headers.authorization;
  if (!header || !header.startsWith('Bearer ')) {
    return fail(res, '请先登录', 401, 1003);
  }

  const token = header.split(' ')[1];
  try {
    const decoded = jwt.verify(token, env.JWT_SECRET);
    req.user = decoded;   // { id, username, role }
    next();
  } catch (err) {
    // 让 errorHandler 统一处理 JWT 错误
    next(err);
  }
}

/**
 * 必须是厨师角色
 */
function chefOnly(req, res, next) {
  if (!req.user || req.user.role !== 'chef') {
    return fail(res, '仅厨师可操作', 403, 1004);
  }
  next();
}

module.exports = { authRequired, chefOnly };
