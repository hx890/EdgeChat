# Cloudflare 依赖分析与 Java 替代方案

> 自动生成自 Phase 1 项目扫描
> 源项目：Edgechat (Cloudflare Workers)

---

## 1. 依赖总览

| Cloudflare 能力 | Binding | 用途 | 使用位置 | Java 替代方案 |
|----------------|---------|------|---------|--------------|
| D1 Database | `DB` | 主数据库 | auth, session, db, gc, api/* | PostgreSQL / MySQL |
| KV Namespace | `SESSIONS` | Session 存储 | auth, session, middleware | Redis (Hash + TTL) |
| R2 Bucket | `FILES` | 文件存储 | upload, gc | MinIO / S3 Compatible |
| Durable Objects | `CHANNEL_ROOM` | WebSocket 房间 | ChannelRoom.js | Spring WebSocket + Redis Pub/Sub |
| Durable Objects | `SCHEDULER` | 定时 GC | Scheduler.js | Spring @Scheduled / Quartz |
| Cron Triggers | - | 每日 GC | wrangler.toml | Spring @Scheduled |
| Assets | - | 前端静态资源 | wrangler.toml | Nginx / Spring Static Resources |
| Cache API | - | 文件浏览器缓存 | upload.js | Spring Cache + CDN Headers |
| env bindings | - | 环境变量配置 | wrangler.toml | Spring application.yml |

---

## 2. 详细分析

---

### 2.1 D1 Database (Binding: `DB`)

**Cloudflare 特性：**
- 基于 SQLite 的边缘数据库
- 支持 `prepare().bind().all() / .run()` API
- 支持 `db.batch()` 批量执行
- 自动在边缘节点复制
- `result.meta.last_row_id` 获取自增 ID
- `result.meta.changes` 获取影响行数

**项目使用模式：**

```javascript
// 单条查询
const { results } = await env.DB.prepare('SELECT ...').bind(userId).all();

// 单条执行
const result = await env.DB.prepare('INSERT ...').bind(...).run();
const newId = result.meta.last_row_id;

// 批量执行（事务）
await env.DB.batch([
  env.DB.prepare('INSERT ...').bind(...),
  env.DB.prepare('INSERT ...').bind(...)
]);
```

**Java 替代方案：PostgreSQL**

| D1 特性 | PostgreSQL 替代 |
|---------|----------------|
| `prepare().bind()` | `JdbcTemplate` / `NamedParameterJdbcTemplate` |
| `.all()` | `query()` |
| `.run()` | `update()` |
| `.batch()` | `@Transactional` + 多次 `update()` |
| `meta.last_row_id` | `KeyHolder` + `GeneratedKeyHolder` |
| `meta.changes` | `update()` 返回值 |
| SQLite 语法 | PostgreSQL 语法（需调整） |

**迁移注意事项：**
- SQLite `INSERT OR IGNORE` → PostgreSQL `INSERT ... ON CONFLICT DO NOTHING`
- SQLite `datetime('now')` → PostgreSQL `NOW()` / `CURRENT_TIMESTAMP`
- SQLite `GROUP_CONCAT` → PostgreSQL `STRING_AGG`
- SQLite `NULLS LAST` → PostgreSQL 原生支持
- SQLite `AUTOINCREMENT` → PostgreSQL `SERIAL` / `BIGSERIAL`
- D1 不支持外键强制 → PostgreSQL 可启用外键约束
- 需要引入连接池 (HikariCP)

---

### 2.2 KV Namespace (Binding: `SESSIONS`)

**Cloudflare 特性：**
- 全球分布式 Key-Value 存储
- 最终一致性（约 60 秒传播）
- 支持 `expirationTtl` 自动过期
- `get() / put() / delete()` API
- 值最大 25MB

**项目使用模式：**

```javascript
// 写入 session (TTL 7天)
await env.SESSIONS.put(token, JSON.stringify(session), {
  expirationTtl: 60 * 60 * 24 * 7
});

// 读取 session
const raw = await env.SESSIONS.get(token);
const session = JSON.parse(raw);

// 删除 session
await env.SESSIONS.delete(token);
```

**Session 数据结构：**
```json
{
  "token": "base64url-string",
  "userId": 1,
  "username": "admin",
  "displayName": "管理员",
  "avatarUrl": "/files/avatar-key",
  "isAdmin": true,
  "sessionVersion": 0
}
```

**Java 替代方案：Redis**

| KV 特性 | Redis 替代 |
|---------|-----------|
| `put(key, value, { expirationTtl })` | `SET key value EX ttl` |
| `get(key)` | `GET key` |
| `delete(key)` | `DEL key` |
| JSON 序列化 | Jackson / Gson 序列化 |
| 全局分布式 | Redis Cluster / Sentinel |
| 最终一致性 | 强一致性（单节点）/ 最终一致性（集群） |

**迁移注意事项：**
- KV 的最终一致性在 Java 端可改为 Redis 强一致性，行为更可靠
- Session TTL 从 KV 的秒级精度改为 Redis 的秒级精度，无差异
- 需要引入 Redis 客户端 (Lettuce / Jedis)
- 考虑使用 Spring Session + Redis 作为标准方案

---

### 2.3 R2 Bucket (Binding: `FILES`)

**Cloudflare 特性：**
- S3 兼容对象存储
- 支持 `put() / get() / delete()` API
- 自动设置 `httpMetadata` (Content-Type, Cache-Control)
- 支持 `customMetadata`
- `writeHttpMetadata(headers)` 自动写入 HTTP 头
- `httpEtag` 提供 ETag
- `uploaded` 时间戳

**项目使用模式：**

```javascript
// 上传文件
await env.FILES.put(key, arrayBuffer, {
  httpMetadata: {
    contentType: 'image/jpeg',
    cacheControl: 'public, max-age=31536000, immutable'
  },
  customMetadata: {
    filename: 'photo.jpg'
  }
});

// 下载文件
const object = await env.FILES.get(key);
object.writeHttpMetadata(headers);
headers.set('etag', object.httpEtag);

// 删除文件
await env.FILES.delete(key);
```

**Java 替代方案：MinIO / S3 Compatible Storage**

| R2 特性 | MinIO/S3 替代 |
|---------|--------------|
| `put(key, body, metadata)` | `putObject(PutObjectRequest)` |
| `get(key)` | `getObject(GetObjectRequest)` |
| `delete(key)` | `deleteObject(DeleteObjectRequest)` |
| `httpMetadata` | `ObjectMetadata` |
| `customMetadata` | `userMetadata` |
| `httpEtag` | `ETag` from response |
| `uploaded` | `Last-Modified` from response |
| 全球 CDN | Nginx 反代 + CDN |

**迁移注意事项：**
- MinIO 完全兼容 S3 API，迁移成本低
- 文件 key 格式 `{userId}/{timestamp}-{uuid}{ext}` 保持不变
- 需要自行实现安全响应头（CSP, nosniff 等）
- 需要自行实现 ETag 条件请求
- 需要自行实现 Content-Disposition 逻辑
- 考虑使用 AWS S3 SDK 或 MinIO Java SDK

---

### 2.4 Durable Objects - ChannelRoom (Binding: `CHANNEL_ROOM`)

**Cloudflare 特性：**
- 单例有状态计算单元
- 同一 ID 的请求保证路由到同一实例
- 内置 WebSocket 支持 (`WebSocketPair`, `acceptWebSocket`)
- `serializeAttachment / deserializeAttachment` 持久化连接元数据
- `state.getWebSockets()` 恢复断线连接
- 内存级 `connections` Map 管理广播
- 自动扩缩容（单房间单实例）

**项目使用模式：**

```javascript
// Worker 端路由到 DO
const stub = c.env.CHANNEL_ROOM.get(
  c.env.CHANNEL_ROOM.idFromName(`${kind}:${id}`)
);
return stub.fetch(request);

// DO 端 WebSocket 处理
const pair = new WebSocketPair();
const [client, server] = Object.values(pair);
this.state.acceptWebSocket(server);
server.serializeAttachment({ principal, room });

// 广播消息
broadcast(packet) {
  for (const socket of this.connections.keys()) {
    socket.send(packet);
  }
}
```

**ChannelRoom 核心逻辑：**
1. WebSocket 升级 + 认证
2. 连接管理（Map<WebSocket, Meta>）
3. 接收 `send` 类型消息
4. 插入消息到 D1
5. 广播 `message` 类型给所有连接
6. 连接关闭/错误时清理

**Java 替代方案：Spring WebSocket + Redis Pub/Sub**

| DO 特性 | Java 替代 |
|---------|----------|
| 单例房间实例 | Spring `@ServerEndpoint` 或 STOMP |
| `WebSocketPair` | JSR-356 `Session` |
| `acceptWebSocket` | `@OnOpen` |
| `connections` Map | `CopyOnWriteArrayList<Session>` |
| `broadcast()` | Redis Pub/Sub 发布 |
| `serializeAttachment` | Session 属性 / Redis Hash |
| `state.getWebSockets()` | Redis 维护连接注册表 |
| 单房间单实例 | Redis 频道隔离 |
| 自动路由 | Spring WebSocket 路由 |

**架构设计：**

```
Client ←WebSocket→ Spring Server ←Redis Pub/Sub→ Spring Server ←WebSocket→ Client
                              ↕
                         PostgreSQL
```

- 每个 Spring 实例维护本地 WebSocket 连接
- 消息通过 Redis Pub/Sub 跨实例广播
- 房间频道: `chat:room:{kind}:{id}`
- 连接注册: Redis Hash `ws:room:{kind}:{id}` → Set<sessionId>

**迁移注意事项：**
- DO 的单实例保证在分布式环境中需要通过 Redis 分布式锁或一致性哈希实现
- WebSocket 重连机制需要前端配合（前端已有 close/error 事件处理）
- 需要考虑 WebSocket 连接数上限（Tomcat 默认 200，需调整）
- 消息广播延迟从内存级变为 Redis 网络级（<1ms）

---

### 2.5 Durable Objects - Scheduler (Binding: `SCHEDULER`)

**Cloudflare 特性：**
- 使用 `state.storage.setAlarm()` 设置定时任务
- `alarm()` 回调执行 GC
- 保证单次执行（DO 单例）

**项目使用模式：**

```javascript
// 设置每日 UTC 3:00 的闹钟
await this.state.storage.setAlarm(nextDailyUtcHour(3));

// 闹钟回调
async alarm() {
  await runScheduledGc(this.env);
  await this.state.storage.setAlarm(nextDailyUtcHour(3));
}
```

**Java 替代方案：Spring @Scheduled / Quartz**

| Scheduler 特性 | Java 替代 |
|---------------|----------|
| `setAlarm()` | `@Scheduled(cron = "0 0 19 * * ?")` |
| `alarm()` 回调 | `@Scheduled` 方法 |
| 单例保证 | `@SchedulerLock` (ShedLock) / 分布式锁 |
| DO storage | 无需（直接操作 DB） |

**GC 任务清单：**
1. R2 删除重试队列处理
2. 过期消息硬删除
3. 过期邀请链接硬删除
4. 过期频道硬删除（含 R2 资源清理）
5. 过期用户硬删除（含 R2 资源清理）

**迁移注意事项：**
- Cron 时间: Workers UTC 19:00 = 北京时间 03:00，Java 端需配置时区
- 多实例部署需要 ShedLock 防止重复执行
- GC 的 R2 删除失败重试机制需迁移到 MinIO

---

### 2.6 Cron Triggers

**Cloudflare 配置：**
```toml
[triggers]
crons = ["0 19 * * *"]
```

**Java 替代方案：**
```java
@Scheduled(cron = "0 0 19 * * ?", zone = "UTC")
public void runScheduledGc() { ... }
```

或使用 Quartz Scheduler 支持更灵活的调度。

---

### 2.7 Assets (静态资源服务)

**Cloudflare 配置：**
```toml
[assets]
directory = "./frontend/dist"
not_found_handling = "single-page-application"
run_worker_first = ["/api/*", "/files/*"]
```

**Java 替代方案：**

| Assets 特性 | Java 替代 |
|------------|----------|
| SPA fallback | Spring `ResourceHandler` + SPA 重定向 |
| `run_worker_first` | Controller 优先匹配 |
| 全球 CDN | Nginx 静态资源 + CDN |
| 自动压缩 | Spring `server.compression.enabled=true` |

**建议：** 前端独立部署（Nginx / Vercel），Java 后端仅提供 API

---

### 2.8 Cache API

**项目使用：**
- 文件下载: `Cache-Control: public, max-age=31536000, immutable`
- ETag 条件请求: `If-None-Match` → 304
- R2 对象自带 ETag

**Java 替代方案：**
- Spring `@Cacheable` / Caffeine 本地缓存
- Redis 缓存层
- HTTP 缓存头由 Controller 直接设置
- ETag 支持通过 `ShallowEtagHeaderFilter` 或手动实现

---

### 2.9 环境变量 (env bindings)

**Cloudflare 配置：**
```toml
[vars]
ADMIN_USERNAMES = "admin"
MESSAGE_RETENTION_DAYS = "7"
SOFT_DELETE_RETENTION_DAYS = "60"
GC_BATCH_SIZE = "500"
GC_MAX_BATCHES_PER_RUN = "20"
R2_DELETE_MAX_RETRY = "8"
ALLOWED_FILE_TYPES = "image/,video/,application/pdf,text/"
MAX_FILE_SIZE = "20971520"
```

**Java 替代方案：**

```yaml
# application.yml
edgechat:
  admin-usernames: "admin"
  message-retention-days: 7
  soft-delete-retention-days: 60
  gc-batch-size: 500
  gc-max-batches-per-run: 20
  r2-delete-max-retry: 8
  allowed-file-types: "image/,video/,application/pdf,text/"
  max-file-size: 20971520
```

使用 `@ConfigurationProperties` 绑定。

---

## 3. 迁移复杂度评估

| 依赖 | 复杂度 | 风险 | 说明 |
|------|--------|------|------|
| D1 → PostgreSQL | 🟡 中 | SQL 方言差异 | 需调整 SQL 语法，逻辑不变 |
| KV → Redis | 🟢 低 | API 1:1 映射 | 简单 key-value + TTL |
| R2 → MinIO | 🟢 低 | S3 兼容 | API 几乎一致 |
| ChannelRoom DO → Spring WebSocket + Redis | 🔴 高 | 架构变更最大 | 从单实例 DO 变为分布式 WebSocket |
| Scheduler DO → @Scheduled | 🟢 低 | 需加分布式锁 | 逻辑简单 |
| Cron → @Scheduled | 🟢 低 | 时区注意 | 配置迁移 |
| Assets → 独立部署 | 🟢 低 | 前后端分离 | 标准做法 |
| env → application.yml | 🟢 低 | 配置映射 | 标准做法 |

---

## 4. 关键迁移路径

```
Workers (当前)
  │
  ├── D1 ──────────→ PostgreSQL + HikariCP + JdbcTemplate
  ├── KV ───────────→ Redis + Spring Session / Lettuce
  ├── R2 ───────────→ MinIO + Amazon S3 SDK
  ├── ChannelRoom ──→ Spring WebSocket + Redis Pub/Sub
  ├── Scheduler ────→ Spring @Scheduled + ShedLock
  ├── Cron ─────────→ Spring @Scheduled
  ├── Assets ───────→ Nginx / 独立前端部署
  └── env ──────────→ application.yml + @ConfigurationProperties
```
