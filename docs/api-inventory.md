# API 接口清单

> 自动生成自 Phase 1 项目扫描
> 源项目：Edgechat (Cloudflare Workers + Hono)

---

## 总览

| 分类 | 接口数 | 认证要求 |
|------|--------|----------|
| 公开接口 | 4 | 无 |
| 认证接口 | 4 | Bearer Token |
| 用户接口 | 3 | Bearer Token |
| 频道接口 | 8 | Bearer Token |
| 私信接口 | 2 | Bearer Token |
| 消息接口 | 1 | Bearer Token |
| 文件接口 | 2 | Bearer Token (上传) / 无 (下载) |
| WebSocket | 1 | Bearer Token |
| 管理员接口 | 16 | Bearer Token + Admin |

---

## 公开接口

---

### GET /api/health

Purpose: 健康检查

Auth: 无

Middleware: CORS

Rate Limit: 无

Cache: 无

Request: 无

Response:
```json
{
  "ok": true
}
```

Dependencies: 无

Business Flow: 直接返回 `{ ok: true }`

---

### GET /api/site

Purpose: 获取站点设置（名称、图标）

Auth: 无

Middleware: CORS

Rate Limit: 无

Cache: 无

Request: 无

Response:
```json
{
  "site": {
    "siteName": "Edgechat",
    "siteIconUrl": ""
  }
}
```

Dependencies: D1 (site_settings 表)

Business Flow: 查询 site_settings 表，将 key-value 映射为对象返回

---

### GET /api/register-links/:token

Purpose: 获取注册邀请链接信息

Auth: 无

Middleware: CORS

Rate Limit: 无

Cache: 无

Request:
- Path: `token` (string, required)

Response:
```json
{
  "site": {
    "siteName": "Edgechat",
    "siteIconUrl": ""
  },
  "invite": {
    "note": "备注",
    "createdAt": "2026-04-09T00:00:00"
  }
}
```

Error:
- 404: `{ "error": "注册链接不存在" }` / `{ "error": "注册链接已失效" }`

Dependencies: D1 (registration_invites, site_settings)

Business Flow:
1. 验证 token 非空
2. 查询 registration_invites 表
3. 检查是否已删除或已消费
4. 返回邀请信息 + 站点设置

---

### POST /api/register-links/:token/register

Purpose: 通过邀请链接注册新用户

Auth: 无

Middleware: CORS

Rate Limit: 无

Cache: 无

Request:
- Path: `token` (string, required)
- Body:
```json
{
  "username": "string",
  "password": "string",
  "displayName": "string (optional, defaults to username)"
}
```

Response:
```json
{
  "ok": true
}
```

Error:
- 400: `{ "error": "用户名和密码不能为空" }` / `{ "error": "注册链接已失效" }` / `{ "error": "用户名已存在或注册链接已被使用" }`

Dependencies: D1 (registration_invites, users), PBKDF2 密码哈希

Business Flow:
1. 验证 token 有效且邀请未消费/未删除
2. 使用 PBKDF2 (100000 iterations, SHA-256) 哈希密码
3. 插入 users 表
4. 更新 registration_invites 标记为已消费
5. UNIQUE 约束冲突时返回"用户名已存在"

---

## 认证接口

---

### POST /api/auth/login

Purpose: 用户登录

Auth: 无 (登录前无需认证)

Middleware: CORS

Rate Limit: 无

Cache: 无

Request:
```json
{
  "username": "string",
  "password": "string"
}
```

Response:
```json
{
  "token": "base64url-encoded-32-byte-token",
  "session": {
    "token": "base64url-encoded-32-byte-token",
    "userId": 1,
    "username": "admin",
    "displayName": "管理员",
    "avatarUrl": "/files/avatar-key",
    "isAdmin": true,
    "sessionVersion": 0
  }
}
```

Error:
- 400: `{ "error": "请输入用户名和密码" }`
- 401: `{ "error": "账号或密码错误" }`

Dependencies: D1 (users), KV (SESSIONS), PBKDF2 密码验证

Business Flow:
1. 查询 users 表验证用户名存在且未禁用
2. PBKDF2 验证密码
3. 生成 32 字节随机 token (base64url 编码)
4. 构造 session 对象存入 KV (TTL: 7天)
5. 返回 token + session

---

### GET /api/auth/session

Purpose: 获取当前会话信息，刷新 session

Auth: Bearer Token

Middleware: CORS → authMiddleware

Rate Limit: 无

Cache: 无

Request: 无

Response:
```json
{
  "session": {
    "token": "base64url-encoded-32-byte-token",
    "userId": 1,
    "username": "admin",
    "displayName": "管理员",
    "avatarUrl": "/files/avatar-key",
    "isAdmin": true,
    "sessionVersion": 0
  }
}
```

Error:
- 401: `{ "error": "请先登录" }` / `{ "error": "账号已不可用" }`

Dependencies: D1 (users), KV (SESSIONS)

Business Flow:
1. authMiddleware 验证 token
2. 查询 users 表获取最新 display_name, avatar_key, is_disabled
3. 若用户被禁用则删除 session 返回 401
4. 合并最新用户信息到 session 并更新 KV

---

### POST /api/auth/logout

Purpose: 用户登出

Auth: Bearer Token

Middleware: CORS → authMiddleware

Rate Limit: 无

Cache: 无

Request: 无

Response:
```json
{
  "ok": true
}
```

Dependencies: KV (SESSIONS)

Business Flow: 从 KV 删除 session token

---

### POST /api/auth/change-password

Purpose: 修改密码

Auth: Bearer Token

Middleware: CORS → authMiddleware

Rate Limit: 无

Cache: 无

Request:
```json
{
  "currentPassword": "string",
  "newPassword": "string"
}
```

Response:
```json
{
  "ok": true
}
```

Error:
- 400: `{ "error": "请填写完整密码" }` / `{ "error": "当前密码不正确" }`
- 404: `{ "error": "用户不存在" }`

Dependencies: D1 (users), KV (SESSIONS), PBKDF2

Business Flow:
1. 验证当前密码正确
2. PBKDF2 哈希新密码
3. 更新 users 表 password_hash, password_salt, session_version +1
4. 更新 KV 中 session 的 sessionVersion

---

## 用户接口

---

### PATCH /api/me/profile

Purpose: 更新当前用户资料

Auth: Bearer Token

Middleware: CORS → authMiddleware

Rate Limit: 无

Cache: 无

Request:
```json
{
  "displayName": "string (optional)",
  "avatarKey": "string (optional, null to remove)"
}
```

Response:
```json
{
  "session": {
    "token": "...",
    "userId": 1,
    "username": "admin",
    "displayName": "新名称",
    "avatarUrl": "/files/new-avatar-key",
    "isAdmin": true,
    "sessionVersion": 0
  }
}
```

Error:
- 400: `{ "error": "显示名称不能为空" }`

Dependencies: D1 (users), KV (SESSIONS)

Business Flow:
1. 更新 users 表 display_name, avatar_key
2. 重新获取 session 并合并更新
3. 更新 KV 中 session

---

### GET /api/users

Purpose: 获取活跃用户列表（排除自身）

Auth: Bearer Token

Middleware: CORS → authMiddleware

Rate Limit: 无

Cache: 无

Request: 无

Response:
```json
{
  "users": [
    {
      "id": 2,
      "username": "user1",
      "displayName": "用户1",
      "avatarUrl": "/files/avatar-key"
    }
  ]
}
```

Dependencies: D1 (users)

Business Flow: 查询未删除、未禁用、非自身的用户列表，按 display_name 排序

---

### GET /api/bootstrap

Purpose: 初始化加载（用户列表 + 频道列表 + DM 列表）

Auth: Bearer Token

Middleware: CORS → authMiddleware

Rate Limit: 无

Cache: 无

Request: 无

Response:
```json
{
  "users": [
    {
      "id": 2,
      "username": "user1",
      "displayName": "用户1",
      "avatarUrl": ""
    }
  ],
  "channels": [
    {
      "id": 1,
      "name": "general",
      "description": "公共频道",
      "avatarKey": "",
      "avatarUrl": "",
      "kind": "public",
      "ownerDisplayName": "管理员",
      "isMember": true,
      "myRole": "member",
      "canManage": false,
      "memberCount": 5,
      "lastMessageAt": "2026-04-10T12:00:00"
    }
  ],
  "dms": [
    {
      "id": 3,
      "kind": "dm",
      "name": "1:2",
      "lastMessageAt": "2026-04-10T12:00:00",
      "otherUser": {
        "id": 2,
        "username": "user1",
        "displayName": "用户1",
        "avatarUrl": ""
      }
    }
  ]
}
```

Dependencies: D1 (users, channels, channel_members, messages)

Business Flow: 并行查询三组数据，返回完整初始化数据

---

## 频道接口

---

### GET /api/channels

Purpose: 获取频道列表

Auth: Bearer Token

Middleware: CORS → authMiddleware

Rate Limit: 无

Cache: 无

Request: 无

Response:
```json
{
  "channels": [
    {
      "id": 1,
      "name": "general",
      "description": "",
      "avatarKey": "",
      "avatarUrl": "",
      "kind": "public",
      "ownerDisplayName": "管理员",
      "isMember": true,
      "myRole": "member",
      "canManage": false,
      "memberCount": 5,
      "lastMessageAt": null
    }
  ],
  "publicChannels": [...],
  "privateChannels": [...]
}
```

Dependencies: D1 (channels, channel_members, messages)

Business Flow:
1. 查询 public/private 频道
2. public 频道全部可见，private 频道仅成员可见
3. 计算每个频道的 isMember, myRole, canManage, memberCount, lastMessageAt
4. 按 public 优先、name 升序排列

---

### POST /api/channels

Purpose: 创建频道

Auth: Bearer Token

Middleware: CORS → authMiddleware

Rate Limit: 无

Cache: 无

Request:
```json
{
  "name": "string (required)",
  "description": "string (optional)",
  "kind": "public | private (default: public)",
  "memberUserIds": [2, 3],
  "userIds": [2, 3]
}
```

Response:
```json
{
  "channel": {
    "id": 4,
    "name": "新频道",
    "description": "",
    "avatarKey": "",
    "avatarUrl": "",
    "kind": "public",
    "ownerDisplayName": "管理员",
    "isMember": true,
    "myRole": "owner",
    "canManage": true,
    "memberCount": 3
  }
}
```

Error:
- 400: `{ "error": "群组名称不能为空" }` / `{ "error": "群组类型无效" }` / `{ "error": "用户名已存在" }`

Dependencies: D1 (channels, channel_members, users)

Business Flow:
1. 验证 name 非空, kind 为 public/private
2. 验证邀请用户 ID 有效
3. 插入 channels 表
4. 批量插入 channel_members (创建者为 owner, 其余为 member)

---

### POST /api/channels/:channelId/join

Purpose: 加入公开频道

Auth: Bearer Token

Middleware: CORS → authMiddleware

Rate Limit: 无

Cache: 无

Request:
- Path: `channelId` (number, required)

Response:
```json
{
  "ok": true
}
```

Error:
- 404: `{ "error": "群组不存在" }` / `{ "error": "公开群组不存在" }`

Dependencies: D1 (channels, channel_members)

Business Flow:
1. 验证频道存在且为 public
2. INSERT OR IGNORE 加入 channel_members

---

### GET /api/channels/:channelId/members

Purpose: 获取频道成员列表

Auth: Bearer Token

Middleware: CORS → authMiddleware

Rate Limit: 无

Cache: 无

Request:
- Path: `channelId` (number, required)

Response:
```json
{
  "room": {
    "id": 1,
    "name": "general",
    "description": "",
    "avatarKey": "",
    "avatarUrl": "",
    "kind": "public",
    "myRole": "member",
    "canManage": false
  },
  "members": [
    {
      "id": 1,
      "username": "admin",
      "displayName": "管理员",
      "avatarUrl": "",
      "role": "owner",
      "joinedAt": "2026-04-05T00:00:00"
    }
  ]
}
```

Error:
- 403: `{ "error": "无权查看群组成员" }`
- 404: `{ "error": "群组不存在" }`

Dependencies: D1 (channels, channel_members)

Business Flow:
1. 验证频道存在且非 DM
2. 验证用户有权访问
3. 查询成员列表 (owner 优先, display_name 排序)

---

### PATCH /api/channels/:channelId

Purpose: 更新频道信息（名称、头像）

Auth: Bearer Token

Middleware: CORS → authMiddleware

Rate Limit: 无

Cache: 无

Request:
- Path: `channelId` (number, required)
```json
{
  "name": "string (optional)",
  "avatarKey": "string | null (optional)"
}
```

Response:
```json
{
  "channel": {
    "id": 1,
    "name": "新名称",
    "avatarKey": "",
    "avatarUrl": ""
  }
}
```

Error:
- 400: `{ "error": "群组名称不能为空" }` / `{ "error": "群组名称已存在" }`
- 403: `{ "error": "只有群主或管理员可以编辑群组" }`
- 404: `{ "error": "群组不存在" }`

Dependencies: D1 (channels, channel_members)

Business Flow:
1. 验证用户为频道 owner 或 admin
2. 动态构建 UPDATE 语句
3. 处理 UNIQUE 约束冲突

---

### POST /api/channels/:channelId/invite

Purpose: 邀请用户加入频道

Auth: Bearer Token

Middleware: CORS → authMiddleware

Rate Limit: 无

Cache: 无

Request:
- Path: `channelId` (number, required)
```json
{
  "memberUserIds": [2, 3],
  "userIds": [2, 3]
}
```

Response:
```json
{
  "ok": true,
  "members": [...]
}
```

Error:
- 400: `{ "error": "没有可邀请的用户" }`
- 403: `{ "error": "只有群主或管理员可以邀请成员" }`

Dependencies: D1 (channels, channel_members, users)

Business Flow:
1. 验证用户为 owner 或 admin
2. 验证邀请用户 ID 有效
3. 批量 INSERT OR IGNORE channel_members

---

### DELETE /api/channels/:channelId/members/:userId

Purpose: 移除频道成员

Auth: Bearer Token

Middleware: CORS → authMiddleware

Rate Limit: 无

Cache: 无

Request:
- Path: `channelId` (number, required)
- Path: `userId` (number, required)

Response:
```json
{
  "ok": true,
  "members": [...]
}
```

Error:
- 403: `{ "error": "只有群主或管理员可以移除成员" }` / `{ "error": "不能移除群主，请直接删除群组" }`
- 404: `{ "error": "成员不存在" }`

Dependencies: D1 (channels, channel_members)

Business Flow:
1. 验证操作者为 owner 或 admin
2. 验证目标成员存在且非 owner
3. 删除 channel_members 记录

---

### DELETE /api/channels/:channelId

Purpose: 删除频道（软删除）

Auth: Bearer Token

Middleware: CORS → authMiddleware

Rate Limit: 无

Cache: 无

Request:
- Path: `channelId` (number, required)

Response:
```json
{
  "ok": true
}
```

Error:
- 403: `{ "error": "只有群主或管理员可以删除群组" }`

Dependencies: D1 (channels)

Business Flow: 设置 deleted_at = CURRENT_TIMESTAMP (软删除)

---

## 私信接口

---

### GET /api/dm

Purpose: 获取 DM 列表

Auth: Bearer Token

Middleware: CORS → authMiddleware

Rate Limit: 无

Cache: 无

Request: 无

Response:
```json
{
  "dms": [
    {
      "id": 3,
      "kind": "dm",
      "name": "1:2",
      "lastMessageAt": null,
      "otherUser": {
        "id": 2,
        "username": "user1",
        "displayName": "用户1",
        "avatarUrl": ""
      }
    }
  ]
}
```

Dependencies: D1 (channels, channel_members, users, messages)

Business Flow: 查询用户参与的 DM 频道，关联对方用户信息

---

### POST /api/dm/open

Purpose: 打开/创建与指定用户的 DM

Auth: Bearer Token

Middleware: CORS → authMiddleware

Rate Limit: 无

Cache: 无

Request:
```json
{
  "userId": 2
}
```

Response:
```json
{
  "dm": {
    "id": 3,
    "kind": "dm",
    "name": "1:2",
    "otherUser": {
      "id": 2,
      "username": "user1",
      "displayName": "用户1",
      "avatarUrl": ""
    }
  }
}
```

Error:
- 400: `{ "error": "请选择有效用户" }`
- 404: `{ "error": "目标用户不存在" }`

Dependencies: D1 (channels, channel_members, users)

Business Flow:
1. 验证目标用户存在且活跃
2. 按 userId 排序生成 dmKey (如 "1:2")
3. 查找或创建 DM 频道
4. 确保双方均为 channel_members

---

## 消息接口

---

### GET /api/messages

Purpose: 获取消息历史（分页）

Auth: Bearer Token

Middleware: CORS → authMiddleware

Rate Limit: 无

Cache: 无

Request:
- Query: `kind` (public | private | dm, required)
- Query: `roomId` (number, required)
- Query: `before` (number, optional, message id cursor)
- Query: `limit` (number, optional, default 30, max 100)

Response:
```json
{
  "room": {
    "id": 1,
    "kind": "public",
    "name": "general",
    "description": ""
  },
  "messages": [
    {
      "id": 100,
      "content": "Hello",
      "createdAt": "2026-04-10T12:00:00",
      "sender": {
        "id": 1,
        "username": "admin",
        "displayName": "管理员",
        "avatarUrl": ""
      },
      "attachment": null
    }
  ]
}
```

Error:
- 400: `{ "error": "参数无效" }`
- 403: `{ "error": "无权访问该会话" }`

Dependencies: D1 (messages, channels, channel_members, users)

Business Flow:
1. 验证 kind 和 roomId 有效
2. 验证用户有权访问该房间
3. 按 id DESC 分页查询，结果 reverse 为时间正序

---

## 文件接口

---

### POST /api/upload

Purpose: 上传文件

Auth: Bearer Token

Middleware: CORS → authMiddleware

Rate Limit: 无

Cache: 无

Request: `multipart/form-data`
- Field: `file` (File, required)

Response:
```json
{
  "file": {
    "key": "1/1712736000000-uuid.ext",
    "name": "photo.jpg",
    "type": "image/jpeg",
    "size": 102400,
    "url": "/files/1%2F1712736000000-uuid.ext"
  }
}
```

Error:
- 400: `{ "error": "请选择文件" }` / `{ "error": "文件大小不能超过 20MB" }` / `{ "error": "该文件类型不允许上传" }`

Dependencies: R2 (FILES), 环境变量 (MAX_FILE_SIZE, ALLOWED_FILE_TYPES)

Business Flow:
1. 验证文件存在
2. 验证文件大小 ≤ MAX_FILE_SIZE (默认 20MB)
3. 验证 MIME 类型不在 BLOCKED_MIME_TYPES 且在 ALLOWED_FILE_TYPES 白名单
4. 生成 key: `{userId}/{timestamp}-{uuid}{ext}`
5. 上传至 R2，附带 httpMetadata 和 customMetadata

---

### GET /files/:key+

Purpose: 获取文件（下载/预览）

Auth: 无 (公开访问)

Middleware: 无

Rate Limit: 无

Cache: `public, max-age=31536000, immutable` + ETag 支持

Request:
- Path: `key` (string, URL-encoded, required)
- Header: `If-None-Match` (optional, ETag 条件请求)

Response:
- 200: 文件二进制流
- 304: Not Modified (ETag 匹配)
- 404: 文件不存在

Response Headers:
- `Content-Type`: 原始 MIME 类型
- `Cache-Control`: `public, max-age=31536000, immutable`
- `ETag`: R2 对象 ETag
- `Last-Modified`: 上传时间
- `X-Content-Type-Options`: `nosniff`
- `Referrer-Policy`: `no-referrer`
- `Content-Security-Policy`: `sandbox; default-src 'none'; base-uri 'none'; form-action 'none'`
- `Content-Disposition`: inline (图片/视频/PDF) 或 attachment (其他)

Dependencies: R2 (FILES)

Business Flow:
1. 从 R2 获取对象
2. 设置安全响应头
3. 根据 MIME 类型决定 inline/attachment
4. 支持 ETag 条件请求

---

## WebSocket 接口

---

### GET /api/ws/:kind/:id

Purpose: WebSocket 升级，连接到聊天房间

Auth: Bearer Token (通过 query param `token`)

Middleware: CORS → authMiddleware

Rate Limit: 无

Cache: 无

Request:
- Path: `kind` (public | private | dm, required)
- Path: `id` (number, required)
- Query: `token` (string, required)

Upgrade: WebSocket

Dependencies: Durable Object (CHANNEL_ROOM), D1 (channels, channel_members), KV (SESSIONS)

WebSocket 消息协议:

**客户端 → 服务端:**
```json
{
  "type": "send",
  "content": "Hello",
  "attachment": {
    "key": "string",
    "name": "string",
    "type": "string",
    "size": 0
  }
}
```

**服务端 → 客户端:**
```json
{
  "type": "ready",
  "room": {
    "id": 1,
    "kind": "public",
    "name": "general"
  }
}
```

```json
{
  "type": "message",
  "message": {
    "id": 100,
    "content": "Hello",
    "createdAt": "2026-04-10T12:00:00",
    "sender": {
      "id": 1,
      "username": "admin",
      "displayName": "管理员",
      "avatarUrl": ""
    },
    "attachment": null
  }
}
```

```json
{
  "type": "error",
  "error": "Error message"
}
```

Business Flow:
1. Worker 验证 session token
2. 通过内部认证头转发请求到 ChannelRoom Durable Object
3. DO 验证房间访问权限
4. 建立 WebSocketPair，acceptWebSocket
5. 发送 `ready` 消息
6. 收到 `send` 消息时插入 DB 并广播给所有连接
7. 连接关闭/错误时从 connections Map 移除

---

## 管理员接口

> 所有管理员接口需要 Bearer Token + admin 权限
> Middleware: CORS → authMiddleware → adminMiddleware

---

### GET /api/admin/overview

Purpose: 管理员总览面板

Auth: Bearer Token + Admin

Request: 无

Response:
```json
{
  "site": {
    "siteName": "Edgechat",
    "siteIconUrl": ""
  },
  "users": [
    {
      "id": 1,
      "username": "admin",
      "displayName": "管理员",
      "avatarUrl": "",
      "isDisabled": false,
      "createdAt": "2026-04-05T00:00:00"
    }
  ],
  "channels": [
    {
      "id": 1,
      "name": "general",
      "description": "",
      "kind": "public",
      "createdAt": "2026-04-05T00:00:00",
      "ownerDisplayName": "管理员",
      "memberCount": 5,
      "messageCount": 100
    }
  ],
  "dms": [
    {
      "id": 3,
      "name": "1:2",
      "participants": "用户1 / 用户2",
      "createdAt": "2026-04-06T00:00:00",
      "messageCount": 50
    }
  ]
}
```

Dependencies: D1 (users, channels, channel_members, messages, site_settings)

---

### GET /api/admin/site-settings

Purpose: 获取站点设置

Auth: Bearer Token + Admin

Response:
```json
{
  "site": {
    "siteName": "Edgechat",
    "siteIconUrl": ""
  }
}
```

Dependencies: D1 (site_settings)

---

### PATCH /api/admin/site-settings

Purpose: 更新站点设置

Auth: Bearer Token + Admin

Request:
```json
{
  "siteName": "新名称",
  "siteIconUrl": "https://example.com/icon.png"
}
```

Response:
```json
{
  "site": {
    "siteName": "新名称",
    "siteIconUrl": "https://example.com/icon.png"
  }
}
```

Error:
- 400: `{ "error": "站点名称不能为空" }`

Dependencies: D1 (site_settings)

---

### GET /api/admin/register-links

Purpose: 获取所有注册邀请链接

Auth: Bearer Token + Admin

Response:
```json
{
  "invites": [
    {
      "id": 1,
      "token": "base64url-token",
      "note": "备注",
      "createdAt": "2026-04-09T00:00:00",
      "consumedAt": null,
      "deletedAt": null,
      "creatorDisplayName": "管理员",
      "consumerDisplayName": "",
      "isAvailable": true
    }
  ]
}
```

Dependencies: D1 (registration_invites, users)

---

### POST /api/admin/register-links

Purpose: 创建注册邀请链接

Auth: Bearer Token + Admin

Request:
```json
{
  "note": "备注信息"
}
```

Response:
```json
{
  "invite": {
    "id": 2,
    "token": "base64url-token",
    "note": "备注信息",
    "createdAt": "2026-04-09T12:00:00.000Z",
    "consumedAt": null,
    "deletedAt": null,
    "creatorDisplayName": "管理员",
    "consumerDisplayName": "",
    "isAvailable": true
  }
}
```

Dependencies: D1 (registration_invites)

---

### DELETE /api/admin/register-links/:inviteId

Purpose: 撤销注册邀请链接

Auth: Bearer Token + Admin

Request:
- Path: `inviteId` (number, required)

Response:
```json
{
  "ok": true
}
```

Error:
- 404: `{ "error": "注册链接不存在" }`

Dependencies: D1 (registration_invites)

---

### GET /api/admin/users

Purpose: 获取所有用户列表（管理员视图）

Auth: Bearer Token + Admin

Response:
```json
{
  "users": [
    {
      "id": 1,
      "username": "admin",
      "displayName": "管理员",
      "avatarUrl": "",
      "isDisabled": false,
      "createdAt": "2026-04-05T00:00:00"
    }
  ]
}
```

Dependencies: D1 (users)

---

### POST /api/admin/users

Purpose: 创建用户（管理员）

Auth: Bearer Token + Admin

Request:
```json
{
  "username": "newuser",
  "password": "password123",
  "displayName": "新用户"
}
```

Response:
```json
{
  "user": {
    "id": 5,
    "username": "newuser",
    "displayName": "新用户",
    "isDisabled": false
  }
}
```

Error:
- 400: `{ "error": "用户名和密码不能为空" }` / `{ "error": "用户名已存在" }`

Dependencies: D1 (users), PBKDF2

---

### PATCH /api/admin/users/:userId

Purpose: 更新用户信息（禁用/启用、修改显示名）

Auth: Bearer Token + Admin

Request:
- Path: `userId` (number, required)
```json
{
  "isDisabled": true,
  "displayName": "新名称"
}
```

Response:
```json
{
  "ok": true
}
```

Dependencies: D1 (users)

Business Flow: 禁用时自动 bump session_version 强制下线

---

### POST /api/admin/users/:userId/reset-password

Purpose: 重置用户密码

Auth: Bearer Token + Admin

Request:
- Path: `userId` (number, required)
```json
{
  "password": "newpassword"
}
```

Response:
```json
{
  "ok": true
}
```

Error:
- 400: `{ "error": "新密码不能为空" }`

Dependencies: D1 (users), PBKDF2

Business Flow: 重置密码并 bump session_version 强制下线

---

### DELETE /api/admin/users/:userId

Purpose: 删除用户（软删除）

Auth: Bearer Token + Admin

Request:
- Path: `userId` (number, required)

Response:
```json
{
  "ok": true
}
```

Dependencies: D1 (users)

Business Flow: 设置 deleted_at, is_disabled=1, session_version+1

---

### GET /api/admin/channels

Purpose: 获取所有频道列表（管理员视图）

Auth: Bearer Token + Admin

Response:
```json
{
  "channels": [
    {
      "id": 1,
      "name": "general",
      "description": "",
      "avatarKey": "",
      "avatarUrl": "",
      "kind": "public",
      "createdAt": "2026-04-05T00:00:00",
      "ownerDisplayName": "管理员",
      "memberCount": 5,
      "messageCount": 100
    }
  ]
}
```

Dependencies: D1 (channels, channel_members, messages)

---

### DELETE /api/admin/channels/:channelId

Purpose: 删除频道（管理员）

Auth: Bearer Token + Admin

Request:
- Path: `channelId` (number, required)

Response:
```json
{
  "ok": true
}
```

Dependencies: D1 (channels)

---

### GET /api/admin/dms

Purpose: 获取所有 DM 列表（管理员视图）

Auth: Bearer Token + Admin

Response:
```json
{
  "dms": [
    {
      "id": 3,
      "name": "1:2",
      "participants": "用户1 / 用户2",
      "createdAt": "2026-04-06T00:00:00",
      "messageCount": 50
    }
  ]
}
```

Dependencies: D1 (channels, channel_members, users, messages)

---

### GET /api/admin/messages/search

Purpose: 搜索消息

Auth: Bearer Token + Admin

Request:
- Query: `keyword` (string, optional)
- Query: `channelId` (number, optional)
- Query: `userId` (number, optional)
- Query: `kind` (public | private | dm, optional)
- Query: `limit` (number, optional, default 50, max 200)

Response:
```json
{
  "messages": [
    {
      "id": 100,
      "content": "Hello",
      "attachmentName": "photo.jpg",
      "createdAt": "2026-04-10T12:00:00",
      "room": {
        "id": 1,
        "name": "general",
        "kind": "public"
      },
      "sender": {
        "id": 1,
        "username": "admin",
        "displayName": "管理员"
      }
    }
  ]
}
```

Dependencies: D1 (messages, channels, users)

---

### GET /api/admin/rooms/:kind/:roomId/messages

Purpose: 管理员查看任意房间消息

Auth: Bearer Token + Admin

Request:
- Path: `kind` (public | private | dm, required)
- Path: `roomId` (number, required)
- Query: `before` (number, optional, cursor)

Response:
```json
{
  "room": {
    "id": 1,
    "name": "general",
    "description": "",
    "avatar_key": "",
    "kind": "public",
    "dm_key": null
  },
  "messages": [...]
}
```

Error:
- 404: `{ "error": "会话不存在" }`

Dependencies: D1 (channels, channel_members, messages, users)

---

## 全局中间件与错误处理

### CORS

- 应用于: `/api/*`
- Origin: `*`
- Allow Headers: `Content-Type`, `Authorization`
- Allow Methods: `GET`, `POST`, `PATCH`, `DELETE`, `OPTIONS`

### Auth Middleware

- 应用于: `/api/*` (在 login/register/site/health 之后)
- Token 提取: `Authorization: Bearer <token>` 或 `?token=<token>`
- 验证流程: KV 查询 → D1 用户状态检查 → session_version 校验

### Admin Middleware

- 应用于: `/api/admin/*`
- 检查: `session.isAdmin === true`

### 错误响应格式

```json
{
  "error": "错误信息（中文）"
}
```

### 404 处理

- `/api/*` 路径: `{ "error": "接口不存在" }` (404)
- 其他路径: `Not Found` (404)

### 全局错误处理

- `ApiError`: 使用其 message 和 status
- 其他错误: `{ "error": "服务器开小差了" }` (500)
