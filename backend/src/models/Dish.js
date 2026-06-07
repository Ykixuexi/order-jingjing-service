// MongoDB 菜品模型 — Mongoose
const mongoose = require('mongoose');

const dishSchema = new mongoose.Schema(
  {
    name: {
      type: String,
      required: [true, '菜品名不能为空'],
      trim: true,
      maxlength: 100,
    },
    price: {
      type: Number,
      required: [true, '价格不能为空'],
      min: [0.01, '价格必须大于 0'],
    },
    image: {
      type: String,
      default: '',        // 图片 URL，可为空
    },
    description: {
      type: String,
      default: '',
      maxlength: 500,
    },
    available: {
      type: Boolean,
      default: true,      // true=上架, false=下架
    },
  },
  {
    timestamps: true,     // 自动 createdAt / updatedAt
  }
);

// 索引：按可用状态 + 创建时间倒序
dishSchema.index({ available: 1, createdAt: -1 });

module.exports = mongoose.model('Dish', dishSchema);
