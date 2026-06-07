const router = require('express').Router();
const Dish = require('../models/Dish');
const { authRequired, chefOnly } = require('../middleware/auth');
const { success, fail } = require('../utils/response');

// ==================== GET /api/dishes ====================
// 浏览菜品（顾客 + 厨师均可，无需登录也能看）
router.get('/', async (req, res, next) => {
  try {
    // 默认只返回上架的菜品；厨师可通过 ?all=true 查看全部
    const filter = req.query.all === 'true' ? {} : { available: true };
    const dishes = await Dish.find(filter).sort({ createdAt: -1 });
    return success(res, dishes);
  } catch (err) {
    next(err);
  }
});

// ==================== GET /api/dishes/:id ====================
// 查看单个菜品
router.get('/:id', async (req, res, next) => {
  try {
    const dish = await Dish.findById(req.params.id);
    if (!dish) {
      return fail(res, '菜品不存在', 404);
    }
    return success(res, dish);
  } catch (err) {
    next(err);
  }
});

// ==================== POST /api/dishes ====================
// 新增菜品（仅厨师）
router.post('/', authRequired, chefOnly, async (req, res, next) => {
  try {
    const { name, price, image, description } = req.body;
    const dish = await Dish.create({ name, price, image, description });
    return success(res, dish, '菜品上架成功', 201);
  } catch (err) {
    next(err);
  }
});

// ==================== PUT /api/dishes/:id ====================
// 编辑菜品（仅厨师）
router.put('/:id', authRequired, chefOnly, async (req, res, next) => {
  try {
    const { name, price, image, description, available } = req.body;
    const dish = await Dish.findByIdAndUpdate(
      req.params.id,
      { name, price, image, description, available },
      { new: true, runValidators: true }
    );
    if (!dish) {
      return fail(res, '菜品不存在', 404);
    }
    return success(res, dish, '菜品更新成功');
  } catch (err) {
    next(err);
  }
});

// ==================== PATCH /api/dishes/:id/toggle ====================
// 上架/下架切换（仅厨师）
router.patch('/:id/toggle', authRequired, chefOnly, async (req, res, next) => {
  try {
    const dish = await Dish.findById(req.params.id);
    if (!dish) {
      return fail(res, '菜品不存在', 404);
    }
    dish.available = !dish.available;
    await dish.save();
    return success(res, dish, dish.available ? '已上架' : '已下架');
  } catch (err) {
    next(err);
  }
});

module.exports = router;
