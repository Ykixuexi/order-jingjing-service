// 全局错误处理中间件
const { fail } = require('../utils/response');

function errorHandler(err, req, res, _next) {
  console.error(`❌ [${req.method}] ${req.path}:`, err.message);

  // Mongoose 验证错误
  if (err.name === 'ValidationError') {
    const messages = Object.values(err.errors).map(e => e.message).join('; ');
    return fail(res, messages, 400);
  }

  // JWT 错误
  if (err.name === 'JsonWebTokenError') {
    return fail(res, '无效的 Token', 401, 1001);
  }
  if (err.name === 'TokenExpiredError') {
    return fail(res, 'Token 已过期，请重新登录', 401, 1002);
  }

  // 默认 500
  return fail(res, err.message || '服务器内部错误', 500);
}

module.exports = errorHandler;
