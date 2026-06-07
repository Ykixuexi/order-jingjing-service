# 数据库设计文档 — 安卓点菜系统

## 总览 — 4 种数据库，3 角色

| 数据库 | 用途 | 运行位置 | 原因 |
|---|---|---|---|
| **PostgreSQL** | 用户表 | Railway | 强一致、稳定、关系型 |
| **MongoDB** | 菜品表 | Railway | 非结构化、字段灵活扩展 |
| **MySQL** | 订单表 | Railway | 事务友好、适合状态流转 |
| **SQLite (Room)** | 本地缓存 | Android 端 | 离线读取、减少网络请求 |

---

## 1. PostgreSQL — 用户表

**连接方式**: `DATABASE_URL=postgresql://user:pass@host:5432/order_users`

```sql
CREATE TABLE users (
    id          SERIAL PRIMARY KEY,
    username    VARCHAR(50)  NOT NULL UNIQUE,   -- 用户名，唯一索引自动创建
    password    VARCHAR(255) NOT NULL,           -- bcrypt 哈希
    role        VARCHAR(10)  NOT NULL CHECK (role IN ('customer', 'chef')),
    created_at  TIMESTAMP DEFAULT NOW()
);
```

| 字段 | 类型 | 说明 |
|---|---|---|
| id | SERIAL | 自增主键 |
| username | VARCHAR(50) | 用户名，UNIQUE 唯一索引 |
| password | VARCHAR(255) | bcrypt 加盐哈希，不可逆 |
| role | VARCHAR(10) | customer / chef，CHECK 约束 |
| created_at | TIMESTAMP | 注册时间 |

**索引**:
- PRIMARY KEY: `id`
- UNIQUE: `username`

---

## 2. MongoDB — 菜品表

**连接方式**: `MONGO_URI=mongodb://user:pass@host:27017/order_dishes`

**集合**: `dishes`

```javascript
{
  _id: ObjectId,
  name: "宫保鸡丁",
  price: 28.00,
  image: "https://example.com/gbjd.jpg",    // 图片URL，可选
  description: "经典川菜，麻辣鲜香",          // 简介，可选
  available: true,                           // true=上架, false=下架
  createdAt: ISODate,
  updatedAt: ISODate
}
```

| 字段 | 类型 | 说明 |
|---|---|---|
| _id | ObjectId | 自动生成 |
| name | String | 菜品名，必填，最长100 |
| price | Number | 价格，必填，>0 |
| image | String | 图片URL，可选 |
| description | String | 简介，可选，最长500 |
| available | Boolean | 上架/下架状态 |
| createdAt | Date | Mongoose timestamps 自动管理 |
| updatedAt | Date | Mongoose timestamps 自动管理 |

**索引**:
- 复合索引: `{ available: 1, createdAt: -1 }` — 快速查询上架菜品并按时间排序

---

## 3. MySQL — 订单表

**连接方式**: `MYSQL_URL=mysql://user:pass@host:3306/order_orders`

```sql
CREATE TABLE orders (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    user_id     INT NOT NULL,
    items       JSON NOT NULL COMMENT '订单菜品 [{dishId, name, price, quantity}]',
    total_price DECIMAL(10,2) NOT NULL,
    status      VARCHAR(20) NOT NULL DEFAULT 'pending' COMMENT 'pending | completed',
    created_at  DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user_id (user_id),
    INDEX idx_status (status),
    INDEX idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

| 字段 | 类型 | 说明 |
|---|---|---|
| id | INT | 自增主键 |
| user_id | INT | 下单用户ID |
| items | JSON | 订单菜品明细，格式见下 |
| total_price | DECIMAL(10,2) | 订单总价 |
| status | VARCHAR(20) | pending / completed |
| created_at | DATETIME | 下单时间 |
| updated_at | DATETIME | 最后更新时间 |

**items JSON 格式**:
```json
[
  { "dishId": "670a1b2c...", "name": "宫保鸡丁", "price": 28.00, "quantity": 2 },
  { "dishId": "670a1b3d...", "name": "米饭", "price": 2.00, "quantity": 3 }
]
```

**索引**:
- PRIMARY KEY: `id`
- `idx_user_id` — 查询某用户的所有订单
- `idx_status` — 按状态筛选（待处理/已完成）
- `idx_created_at` — 按时间排序

---

## 4. SQLite (Room) — Android 本地缓存

**使用场景**:
- 顾客浏览菜品 → Room 先展示缓存，再网络刷新
- 顾客查看历史订单 → 离线可看
- 网络不可用时 → 展示最近缓存数据

**实体 1: cached_dishes**

| 字段 | 类型 | 说明 |
|---|---|---|
| id | TEXT (PK) | MongoDB _id |
| name | TEXT | 菜品名 |
| price | REAL | 价格 |
| image | TEXT | 图片URL |
| description | TEXT | 简介 |
| available | INTEGER | 0/1 |
| cachedAt | INTEGER | 缓存时间戳 |

**实体 2: cached_orders**

| 字段 | 类型 | 说明 |
|---|---|---|
| id | INTEGER (PK) | MySQL 订单ID |
| userId | INTEGER | 用户ID |
| itemsJson | TEXT | JSON 序列化的菜品列表 |
| totalPrice | REAL | 总价 |
| status | TEXT | pending/completed |
| createdAt | TEXT | 下单时间 |
| cachedAt | INTEGER | 缓存时间戳 |

---

## 5. Railway 环境变量

在 Railway 项目设置中添加：

```
PORT=3000
JWT_SECRET=a1b2c3d4e5f6...随机字符串

# PostgreSQL — 用户表
DATABASE_URL=postgresql://postgres:password@host.railway.app:5432/order_users

# MySQL — 订单表
MYSQL_URL=mysql://root:password@host.railway.app:3306/order_orders

# MongoDB — 菜品表
MONGO_URI=mongodb://mongo:password@host.railway.app:27017/order_dishes

# 厨师账号
CHEF_USERNAME=chef
CHEF_PASSWORD=chef123456
```
