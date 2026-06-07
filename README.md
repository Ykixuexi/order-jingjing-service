# 🍽️ 点菜系统 (Order Jingjing Service)

> 安卓点菜系统 — 顾客端 + 厨师端，同一 App，Railway 云端部署

[![Kotlin](https://img.shields.io/badge/Kotlin-1.9-7F52FF?logo=kotlin)](https://kotlinlang.org)
[![Node.js](https://img.shields.io/badge/Node.js-20-339933?logo=node.js)](https://nodejs.org)
[![Express](https://img.shields.io/badge/Express-4.21-000000?logo=express)](https://expressjs.com)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-用户表-4169E1?logo=postgresql)](https://www.postgresql.org)
[![MongoDB](https://img.shields.io/badge/MongoDB-菜品表-47A248?logo=mongodb)](https://www.mongodb.com)
[![MySQL](https://img.shields.io/badge/MySQL-订单表-4479A1?logo=mysql)](https://www.mysql.com)
[![Railway](https://img.shields.io/badge/Deploy-Railway-0B0D0E?logo=railway)](https://railway.app)

---

## 📸 系统概览

| 顾客端 | 厨师端 |
|---|---|
| 浏览菜品、加入购物车 | 菜品管理（新增/编辑/下架） |
| 提交订单 | 查看全部订单、修改状态 |
| 查看订单状态（待处理/已完成） | WebSocket 实时新订单弹窗 |

**同一个 APK**，注册时选择「顾客」或「厨师」身份，登录后自动跳转不同界面。

---

## 🏗️ 系统架构

```
┌─────────────────────────────┐
│        Android App           │
│   Kotlin · MVVM · Room       │
│                              │
│  ┌──────────┐ ┌──────────┐  │
│  │ 顾客端    │ │ 厨师端    │  │
│  │·菜单·购物车│ │·菜品管理  │  │
│  │·订单状态  │ │·订单管理  │  │
│  └──────────┘ └──────────┘  │
│  ┌──────────────────────┐   │
│  │ Room (SQLite) 本地缓存│   │
│  └──────────────────────┘   │
└──────────┬──────────────────┘
           │  HTTP REST + WebSocket
           ▼
┌──────────────────────────────┐
│     Railway 后端              │
│   Node.js · Express           │
│                              │
│  ┌────────┐┌────────┐┌─────┐│
│  │PostgreSQL││MongoDB││MySQL││
│  │ (用户)  ││(菜品) ││(订单)││
│  └────────┘└────────┘└─────┘│
└──────────────────────────────┘
```

### 技术栈

| 层 | 技术 |
|---|---|
| Android UI | XML + ViewBinding + Material Design |
| Android 架构 | MVVM (ViewModel + LiveData + Coroutines) |
| 网络请求 | Retrofit 2 + OkHttp 4 |
| 实时通信 | OkHttp WebSocket |
| 本地缓存 | Room (SQLite) |
| 后端框架 | Node.js + Express |
| 鉴权 | JWT + bcryptjs |
| 用户数据 | PostgreSQL |
| 菜品数据 | MongoDB |
| 订单数据 | MySQL |
| 部署 | Railway + Docker |

---

## 🚀 快速开始

### 1. 启动后端

```bash
cd backend
cp .env.example .env
# 编辑 .env 填入数据库连接信息

npm install
npm run dev
# → http://localhost:3000
```

### 2. 运行 Android App

用 Android Studio 打开 `android/` 目录，Run 到模拟器或真机。

首次启动会弹出「服务器设置」页面，输入后端地址即可。之后在登录页底部「⚙️ 服务器设置」随时可改。

| 场景 | 地址示例 |
|---|---|
| 模拟器 + 本地后端 | `http://10.0.2.2:3000` |
| 真机 + 同一 WiFi | `http://192.168.x.x:3000` |
| Railway 部署 | `https://xxx.railway.app` |

### 3. 测试账号

| 角色 | 用户名 | 密码 |
|---|---|---|
| 厨师 | `chef` | `chef123456` |
| 顾客 | 自行注册 | 自行注册 |

---

## 📡 API 概览

| 方法 | 路径 | 说明 | 鉴权 |
|---|---|---|---|
| POST | `/api/auth/register` | 注册 | 无 |
| POST | `/api/auth/login` | 登录 | 无 |
| GET | `/api/dishes` | 浏览菜品 | 无 |
| POST | `/api/dishes` | 新增菜品 | 厨师 |
| PUT | `/api/dishes/:id` | 编辑菜品 | 厨师 |
| PATCH | `/api/dishes/:id/toggle` | 上下架 | 厨师 |
| POST | `/api/orders` | 下单 | 顾客 |
| GET | `/api/orders` | 查订单 | 登录 |
| PATCH | `/api/orders/:id/status` | 改状态 | 厨师 |
| WS | `/ws` | 实时通知 | 厨师 JWT |

> 完整 API 文档见 [`docs/API.md`](docs/API.md)

---

## 🔄 实时下单流程

```
顾客下单 (HTTP POST /api/orders)
    ↓
后端写入 MySQL + 通过 WebSocket 广播
    ↓
厨师端弹窗 🔔 "新订单 #5 — ¥128.00"
    ↓
厨师点击「标记完成」
    ↓
订单状态更新
```

**不依赖轮询，厨师端无需手动刷新。**

---

## 🗄️ 数据库设计

| 数据库 | 表/集合 | 用途 | 关键字段 |
|---|---|---|---|
| PostgreSQL | `users` | 用户账号 | id, username, password(bcrypt), role |
| MongoDB | `dishes` | 菜品信息 | name, price, image, description, available |
| MySQL | `orders` | 订单记录 | id, user_id, items(JSON), total_price, status |
| SQLite(Room) | `cached_dishes` | 菜品缓存 | 同 MongoDB 字段 |
| SQLite(Room) | `cached_orders` | 订单缓存 | 同 MySQL 字段 |

> 详细设计见 [`docs/DATABASE.md`](docs/DATABASE.md)

---

## 🚢 Railway 部署

### 一键部署步骤

1. [Railway](https://railway.app) 新建 Project
2. 添加 **PostgreSQL** + **MySQL** + **MongoDB** 三个数据库
3. 关联 GitHub 仓库，Root Directory 设为 `backend`
4. 配置环境变量：

| 变量 | 值 |
|---|---|
| `PORT` | `3000` |
| `JWT_SECRET` | 随机字符串（≥32字符） |
| `DATABASE_URL` | `${Postgres.DATABASE_URL}` |
| `MYSQL_URL` | `${MySQL.MYSQL_URL}` |
| `MONGO_URI` | `${Mongo.MONGO_URL}` |
| `CHEF_USERNAME` | `chef` |
| `CHEF_PASSWORD` | 自定义密码 |

5. Railway 自动检测 Dockerfile 构建部署

> 详细步骤见 [`docs/DEPLOY.md`](docs/DEPLOY.md)

---

## 📁 项目结构

```
order-jingjing-service/
├── backend/                        # Node.js 后端
│   ├── Dockerfile
│   ├── package.json
│   ├── .env.example
│   └── src/
│       ├── index.js                # 入口（Express + WebSocket）
│       ├── config/
│       │   ├── env.js              # 环境变量校验
│       │   └── db.js               # 三库连接 + 自动建表
│       ├── middleware/
│       │   ├── auth.js             # JWT 鉴权 + 厨师专属
│       │   └── errorHandler.js     # 统一错误处理
│       ├── models/
│       │   ├── User.js             # PostgreSQL
│       │   ├── Dish.js             # MongoDB (Mongoose)
│       │   └── Order.js            # MySQL
│       ├── routes/
│       │   ├── auth.js             # 注册 / 登录
│       │   ├── dishes.js           # 菜品 CRUD
│       │   └── orders.js           # 下单 / 状态
│       ├── websocket/
│       │   └── handler.js          # 连接管理 + 广播
│       └── utils/
│           └── response.js         # 统一 JSON 返回
│
├── android/                        # Android 客户端
│   ├── app/
│   │   ├── build.gradle.kts
│   │   └── src/main/
│   │       ├── AndroidManifest.xml
│   │       ├── java/com/example/ordersystem/
│   │       │   ├── OrderApp.kt              # Application
│   │       │   ├── MainActivity.kt          # 启动路由
│   │       │   ├── data/
│   │       │   │   ├── local/               # Room (SQLite)
│   │       │   │   │   ├── AppDatabase.kt
│   │       │   │   │   ├── dao/
│   │       │   │   │   └── entity/
│   │       │   │   ├── remote/              # Retrofit + WebSocket
│   │       │   │   │   ├── ApiService.kt
│   │       │   │   │   ├── RetrofitClient.kt
│   │       │   │   │   ├── ServerConfig.kt  # 动态服务器地址
│   │       │   │   │   ├── WebSocketClient.kt
│   │       │   │   │   └── dto/
│   │       │   │   └── repository/          # 数据仓库
│   │       │   ├── ui/
│   │       │   │   ├── auth/                # 登录/注册/服务器配置
│   │       │   │   ├── customer/            # 顾客端
│   │       │   │   └── chef/                # 厨师端
│   │       │   └── viewmodel/               # 6 个 ViewModel
│   │       └── res/
│   │           ├── layout/                  # 12 个布局文件
│   │           └── menu/                    # 底部导航菜单
│   ├── build.gradle.kts
│   └── settings.gradle.kts
│
└── docs/                           # 文档
    ├── ARCHITECTURE.md
    ├── API.md
    ├── DATABASE.md
    └── DEPLOY.md
```

---

## 🎓 答辩速记（30 秒版）

> 本系统采用 **PostgreSQL + MongoDB + MySQL** 三库分别存储用户、菜品和订单，后端部署在 Railway，提供 REST API + WebSocket 实时推送。Android 端 Kotlin MVVM 架构，**同一 APK 含顾客端和厨师端**，首次启动配置服务器地址后即可使用。顾客下单通过 WebSocket **实时推送到厨师端弹窗**，无需轮询。

---

## ⚠️ 约束说明

- ❌ 不使用 Firebase Auth
- ❌ 不上线应用商店
- ✅ 所有服务公网可访问（Railway）
- ✅ SQLite 仅用于 Android 本地缓存
- ✅ 面向教学 / 演示 / 毕业设计

---

## 📄 License

MIT — 仅供学习与演示使用。
