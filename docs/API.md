# API 文档 — 安卓点菜系统

## 基础信息

- **Base URL**: `http://<Railway域名>:3000`
- **统一返回格式**:
```json
{
  "code": 0,        // 0=成功, 非0=错误
  "message": "ok",
  "data": { ... }   // 业务数据
}
```

---

## 1. 认证模块 — `/api/auth`

### 1.1 注册

```
POST /api/auth/register
```

**请求体**:
```json
{
  "username": "zhangsan",      // 3-50 字符
  "password": "123456",        // 至少 6 位
  "role": "customer"           // "customer" | "chef"
}
```

**成功响应** (201):
```json
{
  "code": 0,
  "message": "注册成功",
  "data": {
    "token": "eyJhbGciOi...",
    "user": { "id": 1, "username": "zhangsan", "role": "customer" }
  }
}
```

### 1.2 登录

```
POST /api/auth/login
```

**请求体**:
```json
{
  "username": "zhangsan",
  "password": "123456"
}
```

**成功响应** (200):
```json
{
  "code": 0,
  "message": "登录成功",
  "data": {
    "token": "eyJhbGciOi...",
    "user": { "id": 1, "username": "zhangsan", "role": "customer" }
  }
}
```

---

## 2. 菜品模块 — `/api/dishes`

### 2.1 浏览菜品

```
GET /api/dishes
GET /api/dishes?all=true     ← 厨师查看全部（含已下架）
```

**无需登录**

**响应**:
```json
{
  "code": 0,
  "data": [
    {
      "_id": "670a1b2c...",
      "name": "宫保鸡丁",
      "price": 28.00,
      "image": "https://...",
      "description": "经典川菜",
      "available": true
    }
  ]
}
```

### 2.2 查看单个菜品

```
GET /api/dishes/:id
```

### 2.3 新增菜品 ⭐ 厨师

```
POST /api/dishes
Authorization: Bearer <token>
```

```json
{
  "name": "宫保鸡丁",
  "price": 28.00,
  "image": "https://example.com/gbjd.jpg",
  "description": "经典川菜，麻辣鲜香"
}
```

### 2.4 编辑菜品 ⭐ 厨师

```
PUT /api/dishes/:id
Authorization: Bearer <token>
```

```json
{
  "name": "宫保鸡丁(大份)",
  "price": 38.00,
  "image": "...",
  "description": "...",
  "available": true
}
```

### 2.5 上架/下架切换 ⭐ 厨师

```
PATCH /api/dishes/:id/toggle
Authorization: Bearer <token>
```

---

## 3. 订单模块 — `/api/orders`

### 3.1 下单

```
POST /api/orders
Authorization: Bearer <token>
```

**请求体**:
```json
{
  "items": [
    { "dishId": "670a1b2c...", "quantity": 2 },
    { "dishId": "670a1b3d...", "quantity": 1 }
  ]
}
```

**响应** (201):
```json
{
  "code": 0,
  "message": "下单成功",
  "data": {
    "id": 1,
    "userId": 1,
    "items": [
      { "dishId": "...", "name": "宫保鸡丁", "price": 28.00, "quantity": 2 }
    ],
    "totalPrice": 56.00,
    "status": "pending",
    "createdAt": "2025-01-15T10:30:00.000Z"
  }
}
```

### 3.2 查询订单

```
GET /api/orders
Authorization: Bearer <token>
```

- 顾客 → 返回自己的订单
- 厨师 → 返回全部订单

### 3.3 查看单个订单

```
GET /api/orders/:id
Authorization: Bearer <token>
```

### 3.4 修改订单状态 ⭐ 厨师

```
PATCH /api/orders/:id/status
Authorization: Bearer <token>
```

```json
{
  "status": "completed"    // "pending" | "completed"
}
```

---

## 4. WebSocket — `/ws`

### 连接流程

```
1. 客户端连接 ws://<host>:3000/ws
2. 发送认证消息:
   { "type": "auth", "token": "<jwt_token>" }
3. 服务端验证:
   - 通过 → 返回 { "type": "auth_ok", "message": "认证成功，等待新订单..." }
   - 失败 → 返回 { "type": "error", "message": "..." } 并断开
```

### 新订单推送

```json
{
  "type": "new_order",
  "message": "🔔 新订单 #5 — ¥128.00",
  "order": {
    "id": 5,
    "items": [...],
    "totalPrice": 128.00,
    "status": "pending"
  }
}
```

---

## 5. 错误码

| code | 含义 |
|------|------|
| 0 | 成功 |
| 1001 | Token 无效 |
| 1002 | Token 过期 |
| 1003 | 未登录 |
| 1004 | 权限不足（非厨师） |
| -1 | 通用服务器错误 |
