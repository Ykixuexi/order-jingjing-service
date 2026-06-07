const router = require('express').Router();
const jwt = require('jsonwebtoken');
const User = require('../models/User');
const env = require('../config/env');
const { success, fail } = require('../utils/response');

// ==================== POST /api/auth/register ====================
// 注册（顾客或厨师）
router.post('/register', async (req, res, next) => {
  try {
    const { username, password, role } = req.body;

    // 参数校验
    if (!username || !password) {
      return fail(res, '用户名和密码不能为空', 400);
    }
    if (!['customer', 'chef'].includes(role)) {
      return fail(res, '角色只能是 customer 或 chef', 400);
    }
    if (username.length < 3 || username.length > 50) {
      return fail(res, '用户名长度 3-50 字符', 400);
    }
    if (password.length < 6) {
      return fail(res, '密码至少 6 位', 400);
    }

    // 检查是否已存在
    const existing = await User.findByUsername(username);
    if (existing) {
      return fail(res, '用户名已被注册', 409);
    }

    const newUser = await User.create(username, password, role);

    // 生成 JWT
    const token = jwt.sign(
      { id: newUser.id, username: newUser.username, role: newUser.role },
      env.JWT_SECRET,
      { expiresIn: env.JWT_EXPIRES_IN }
    );

    return success(res, {
      token,
      user: { id: newUser.id, username: newUser.username, role: newUser.role },
    }, '注册成功', 201);
  } catch (err) {
    next(err);
  }
});

// ==================== POST /api/auth/login ====================
// 登录
router.post('/login', async (req, res, next) => {
  try {
    const { username, password } = req.body;

    if (!username || !password) {
      return fail(res, '用户名和密码不能为空', 400);
    }

    const user = await User.findByUsername(username);
    if (!user) {
      return fail(res, '用户名或密码错误', 401);
    }

    const valid = await User.comparePassword(password, user.password);
    if (!valid) {
      return fail(res, '用户名或密码错误', 401);
    }

    const token = jwt.sign(
      { id: user.id, username: user.username, role: user.role },
      env.JWT_SECRET,
      { expiresIn: env.JWT_EXPIRES_IN }
    );

    return success(res, {
      token,
      user: { id: user.id, username: user.username, role: user.role },
    }, '登录成功');
  } catch (err) {
    next(err);
  }
});

module.exports = router;
