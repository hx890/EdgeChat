# 消息与 WebSocket 迁移报告

> Phase 4.3-4.5 - 消息历史 + Chat Send + WebSocket
> 迁移日期: 2026-05-16

---

## 迁移范围

| 端点 | 方法 | 状态 |
|------|------|------|
| GET /api/messages | 消息历史 | ✅ 已迁移 |
| GET /api/ws/:kind/:id | WebSocket 实时通信 | ✅ 已迁移 |

---

## 原 Workers 逻辑

### 消息历史
1. 验证 kind/roomId 参数
2. 验证用户有权访问房间
3. 按 id DESC 分页查询
4. 结果 reverse 为时间正序

### WebSocket (ChannelRoom DO)
1. Worker 验证 session → 转发到 DO
2. DO 验证房间访问权限
3. 建立 WebSocketPair
4. 收到 send → 插入 D1 → 广播给所有连接
5. 连接关闭 → 从 connections Map 移除

---

## Java 实现

### MessageServiceImpl
- `listMessages()`: 验证权限 → 分页查询 → reverse → 返回
- `insertMessage()`: 插入消息 → 返回 MessageDto

### ChatWebSocketHandler
- `afterConnectionEstablished()`: 验证认证 → 解析路径 → 验证权限 → 加入房间 → 发送 ready
- `handleTextMessage()`: 解析 JSON → 插入消息 → 广播
- `ConcurrentHashMap<String, CopyOnWriteArrayList<WebSocketSession>>` 管理房间连接

---

## 差异

| Workers (DO) | Java | 影响 |
|-------------|------|------|
| 单实例 Durable Object | 多实例 + 本地内存 Map | 🔴 单实例内广播一致，跨实例需 Redis Pub/Sub |
| WebSocketPair | JSR-356 WebSocket Session | ✅ 等价 |
| serializeAttachment | session.getAttributes() | ✅ 等价 |
| state.getWebSockets() | roomConnections Map | ✅ 等价 |

---

## 风险点

### 1. 多实例广播 (🔴 高风险)

Workers 的 Durable Object 保证同一房间路由到同一实例，天然解决广播一致性。Java 端当前实现仅支持单实例广播。

**缓解措施 (Phase 5/6)**:
- 引入 Redis Pub/Sub 跨实例广播
- 消息发布到 `chat:room:{kind}:{id}` 频道
- 每个实例订阅相关频道

### 2. WebSocket 认证 (🟡 中风险)

Workers 通过 query param `?token=` 认证，Java 端通过 AuthFilter 的 shouldNotFilter 排除 WebSocket 路径，在 handler 中手动验证。

**缓解措施**: WebSocket 握手拦截器中验证 token

### 3. 连接数限制 (🟡 中风险)

Tomcat 默认 WebSocket 连接上限 200。

**缓解措施**: 配置 `server.tomcat.max-connections=10000`

---

## 回滚方案

Workers 代码未修改。WebSocket 连接可直接切回 Workers。
