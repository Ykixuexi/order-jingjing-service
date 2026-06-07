# Railway 部署说明 — 安卓点菜系统

## 前提条件

- Railway 账号 (https://railway.app)
- GitHub 账号（用于关联代码仓库）

---

## 步骤 1: 在 Railway 创建新项目

1. 登录 Railway → 点击 **New Project**
2. 选择 **Deploy from GitHub repo**（或 **Empty Project** 手动配置）

---

## 步骤 2: 添加三个数据库

在项目 Dashboard 中点击 **+ New** → **Database**，分别添加：

### 2.1 PostgreSQL
- 选择 **PostgreSQL**
- Railway 自动生成 `DATABASE_URL`
- 记下连接信息，或直接引用环境变量 `${Postgres.DATABASE_URL}`

### 2.2 MySQL
- 选择 **MySQL**
- Railway 自动生成 `MYSQL_URL`
- 记下连接信息，或直接引用环境变量 `${MySQL.MYSQL_URL}`

### 2.3 MongoDB
- 选择 **MongoDB**
- Railway 自动生成 `MONGO_URI`
- 记下连接信息，或直接引用环境变量 `${Mongo.MONGO_URL}`

---

## 步骤 3: 配置环境变量

在项目 Settings → **Variables** 中添加：

| 变量名 | 值 | 说明 |
|---|---|---|
| `PORT` | `3000` | 服务端口 |
| `JWT_SECRET` | 随机字符串 | JWT 签名密钥，建议 ≥ 32 字符 |
| `DATABASE_URL` | `${Postgres.DATABASE_URL}` | Railway 自动注入 |
| `MYSQL_URL` | `${MySQL.MYSQL_URL}` | Railway 自动注入 |
| `MONGO_URI` | `${Mongo.MONGO_URL}` | Railway 自动注入 |
| `CHEF_USERNAME` | `chef` | 厨师账号 |
| `CHEF_PASSWORD` | `chef123456` | 厨师密码（生产环境请修改） |

> 💡 Railway 会自动将数据库连接字符串注入为环境变量，格式为 `${ServiceName.VAR_NAME}`。

---

## 步骤 4: 部署后端

### 方式 A: GitHub 自动部署（推荐）

1. 将 `backend/` 目录推送到 GitHub
2. 在 Railway 项目中选择 **Deploy from GitHub repo**
3. 设置 **Root Directory** 为 `backend`
4. Railway 自动检测 `package.json` → 执行 `npm install` → `npm start`
5. 等待构建完成，Railway 会提供公网域名

### 方式 B: Docker 部署

项目已包含 `Dockerfile`，Railway 会自动检测并构建：

```dockerfile
FROM node:20-alpine
WORKDIR /app
COPY package.json ./
RUN npm install --production
COPY src/ ./src/
EXPOSE 3000
CMD ["node", "src/index.js"]
```

### 启动命令

```bash
npm start
# 实际执行: node src/index.js
```

---

## 步骤 5: 验证部署

### 健康检查

```bash
curl https://你的项目.railway.app/api/health
```

**预期响应**:
```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "status": "running",
    "timestamp": "2025-01-15T10:00:00.000Z",
    "chefOnline": 0
  }
}
```

### 测试 API

```bash
# 注册顾客
curl -X POST https://你的项目.railway.app/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username":"test","password":"123456","role":"customer"}'

# 登录
curl -X POST https://你的项目.railway.app/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"chef","password":"chef123456"}'
```

---

## 步骤 6: 配置 Android 端

在 `android/app/build.gradle.kts` 中修改：

```kotlin
defaultConfig {
    // 模拟器 → 使用 10.0.2.2
    // 真机 → 使用 Railway 公网域名
    buildConfigField("String", "BASE_URL", "\"https://你的项目.railway.app\"")
    buildConfigField("String", "WS_URL", "\"wss://你的项目.railway.app/ws\"")
}
```

> ⚠️ 注意：Railway 默认支持 HTTPS/WSS，真机使用时请用 `https://` 和 `wss://`。

---

## 常见问题

### Q: 数据库连接失败？
- 确认环境变量中的数据库 URL 格式正确
- 确认 Railway 数据库服务状态为 **Active**
- 查看 Railway Logs 中的错误信息

### Q: WebSocket 连不上？
- Android 模拟器使用 `ws://10.0.2.2:3000/ws`
- 真机使用 `wss://你的域名/ws`（Railway 支持 WSS）
- 确保 Android 端已获取 token 后再连接 WebSocket

### Q: 如何查看日志？
Railway Dashboard → 选择服务 → **Logs** 标签页
