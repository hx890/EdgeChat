# 领域模型

> 自动生成自 Phase 1 项目扫描
> 源项目：Edgechat (Cloudflare Workers)

---

## 1. UML 类图

```
┌─────────────────────────────────────────────────────────┐
│                        User                              │
├─────────────────────────────────────────────────────────┤
│ id: Long (PK, AUTO_INCREMENT)                           │
│ username: String (UNIQUE, NOT NULL)                      │
│ displayName: String (NOT NULL)                           │
│ passwordHash: String (NOT NULL)                          │
│ passwordSalt: String (NOT NULL)                          │
│ avatarKey: String?                                       │
│ registrationInviteId: Long? (UNIQUE)                     │
│ isDisabled: Boolean (DEFAULT false)                      │
│ isAdmin: Boolean (DEFAULT false)                         │
│ sessionVersion: Int (DEFAULT 0)                          │
│ createdAt: LocalDateTime (DEFAULT NOW)                   │
│ updatedAt: LocalDateTime (DEFAULT NOW)                   │
│ deletedAt: LocalDateTime?                                │
└──────────┬──────────────────────────┬───────────────────┘
           │                          │
           │ 1                        │ 1
           │                          │
           ▼ N                        ▼ N
┌──────────────────────┐    ┌─────────────────────────────┐
│  RegistrationInvite  │    │      ChannelMember          │
├──────────────────────┤    ├─────────────────────────────┤
│ id: Long (PK)        │    │ channelId: Long (PK, FK)    │
│ token: String (UNIQUE)│    │ userId: Long (PK, FK)      │
│ note: String         │    │ role: Enum (owner, member)  │
│ createdBy: Long? (FK)│    │ invitedBy: Long? (FK)       │
│ consumedByUserId:    │    │ joinedAt: LocalDateTime     │
│   Long? (FK)         │    └──────────┬──────────────────┘
│ createdAt: LocalDateTime│            │ N
│ consumedAt:          │            │
│   LocalDateTime?     │            ▼ 1
│ deletedAt:           │    ┌─────────────────────────────┐
│   LocalDateTime?     │    │         Channel             │
└──────────────────────┘    ├─────────────────────────────┤
                            │ id: Long (PK, AUTO_INCREMENT)│
                            │ name: String (UNIQUE)        │
                            │ description: String          │
                            │ avatarKey: String?           │
                            │ kind: Enum (public, private, │
                            │       dm)                    │
                            │ dmKey: String? (UNIQUE)      │
                            │ createdBy: Long? (FK)        │
                            │ createdAt: LocalDateTime     │
                            │ deletedAt: LocalDateTime?    │
                            └──────────┬──────────────────┘
                                       │ 1
                                       │
                                       ▼ N
                            ┌─────────────────────────────┐
                            │          Message            │
                            ├─────────────────────────────┤
                            │ id: Long (PK, AUTO_INCREMENT)│
                            │ channelId: Long (FK)        │
                            │ senderId: Long (FK)         │
                            │ content: String             │
                            │ attachmentKey: String?      │
                            │ attachmentName: String?     │
                            │ attachmentType: String?     │
                            │ attachmentSize: Long?       │
                            │ createdAt: LocalDateTime    │
                            │ deletedAt: LocalDateTime?   │
                            └─────────────────────────────┘

┌─────────────────────────────────────────────────────────┐
│                     SiteSettings                         │
├─────────────────────────────────────────────────────────┤
│ settingKey: String (PK)                                  │
│ settingValue: String                                     │
│ updatedAt: LocalDateTime                                 │
└─────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────┐
│                   PendingR2Delete                        │
├─────────────────────────────────────────────────────────┤
│ objectKey: String (PK)                                   │
│ retryCount: Int (DEFAULT 0)                              │
│ nextRetryAt: LocalDateTime                               │
│ lastError: String                                        │
│ createdAt: LocalDateTime                                 │
│ updatedAt: LocalDateTime                                 │
└─────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────┐
│                    Session (KV)                          │
├─────────────────────────────────────────────────────────┤
│ token: String (KV Key)                                   │
│ userId: Long                                             │
│ username: String                                         │
│ displayName: String                                      │
│ avatarUrl: String                                        │
│ isAdmin: Boolean                                         │
│ sessionVersion: Int                                      │
│ TTL: 7 days                                              │
└─────────────────────────────────────────────────────────┘
```

---

## 2. 实体详细说明

---

### 2.1 User (用户)

| 字段 | 类型 | 约束 | 说明 |
|------|------|------|------|
| id | Long | PK, AUTO_INCREMENT | 用户 ID |
| username | String | UNIQUE, NOT NULL | 登录名 |
| displayName | String | NOT NULL | 显示名称 |
| passwordHash | String | NOT NULL | PBKDF2 哈希值 (base64url) |
| passwordSalt | String | NOT NULL | PBKDF2 盐值 (base64url) |
| avatarKey | String? | - | 头像 R2 key |
| registrationInviteId | Long? | UNIQUE | 注册邀请 ID |
| isDisabled | Boolean | DEFAULT false | 是否禁用 |
| isAdmin | Boolean | DEFAULT false | 是否管理员 |
| sessionVersion | Int | DEFAULT 0 | 会话版本（密码修改/禁用时+1强制下线） |
| createdAt | LocalDateTime | DEFAULT NOW | 创建时间 |
| updatedAt | LocalDateTime | DEFAULT NOW | 更新时间 |
| deletedAt | LocalDateTime? | - | 软删除时间 |

**业务规则：**
- 密码使用 PBKDF2 (100000 iterations, SHA-256, 256-bit) 哈希
- 管理员判定: `is_admin=1` 或 `username` 在 `ADMIN_USERNAMES` 列表中
- 软删除时设置 `deleted_at` + `is_disabled=1` + `session_version+1`
- 禁用时 `session_version+1` 强制所有会话失效

---

### 2.2 Channel (频道/房间)

| 字段 | 类型 | 约束 | 说明 |
|------|------|------|------|
| id | Long | PK, AUTO_INCREMENT | 频道 ID |
| name | String | UNIQUE, NOT NULL | 频道名称 |
| description | String | DEFAULT '' | 频道描述 |
| avatarKey | String? | - | 频道头像 R2 key |
| kind | Enum | CHECK (public/private/dm) | 频道类型 |
| dmKey | String? | UNIQUE | DM 标识 (如 "1:2") |
| createdBy | Long? | FK → users.id | 创建者 |
| createdAt | LocalDateTime | DEFAULT NOW | 创建时间 |
| deletedAt | LocalDateTime? | - | 软删除时间 |

**频道类型说明：**
- `public`: 公开频道，所有人可见可加入
- `private`: 私有频道，仅成员可见
- `dm`: 私信频道，系统自动创建，dmKey = 两用户 ID 排序后冒号连接

**业务规则：**
- DM 的 name 等于 dmKey
- DM 频道由 `ensureDmChannel()` 自动创建
- 软删除时设置 `deleted_at`

---

### 2.3 ChannelMember (频道成员)

| 字段 | 类型 | 约束 | 说明 |
|------|------|------|------|
| channelId | Long | PK, FK → channels.id | 频道 ID |
| userId | Long | PK, FK → users.id | 用户 ID |
| role | Enum | CHECK (owner/member), DEFAULT member | 角色 |
| invitedBy | Long? | FK → users.id | 邀请人 |
| joinedAt | LocalDateTime | DEFAULT NOW | 加入时间 |

**业务规则：**
- 频道创建者自动成为 `owner`
- `owner` 可以编辑频道、邀请/移除成员、删除频道
- 管理员 (isAdmin) 等同于 owner 权限
- DM 频道双方均为 `member`

---

### 2.4 Message (消息)

| 字段 | 类型 | 约束 | 说明 |
|------|------|------|------|
| id | Long | PK, AUTO_INCREMENT | 消息 ID |
| channelId | Long | FK → channels.id | 所属频道 |
| senderId | Long | FK → users.id | 发送者 |
| content | String | DEFAULT '' | 消息内容 |
| attachmentKey | String? | - | 附件 R2 key |
| attachmentName | String? | - | 附件原始文件名 |
| attachmentType | String? | - | 附件 MIME 类型 |
| attachmentSize | Long? | - | 附件大小 (bytes) |
| createdAt | LocalDateTime | DEFAULT NOW | 发送时间 |
| deletedAt | LocalDateTime? | - | 软删除时间 |

**业务规则：**
- content 和 attachment 至少有一个非空
- 消息按 id DESC 分页查询，返回时 reverse 为时间正序
- 过期消息由 GC 硬删除（默认 7 天）

---

### 2.5 RegistrationInvite (注册邀请)

| 字段 | 类型 | 约束 | 说明 |
|------|------|------|------|
| id | Long | PK, AUTO_INCREMENT | 邀请 ID |
| token | String | UNIQUE, NOT NULL | 邀请 token (base64url, 24 bytes) |
| note | String | DEFAULT '' | 备注 |
| createdBy | Long? | FK → users.id | 创建者 (管理员) |
| consumedByUserId | Long? | FK → users.id | 消费者 (注册用户) |
| createdAt | LocalDateTime | DEFAULT NOW | 创建时间 |
| consumedAt | LocalDateTime? | - | 消费时间 |
| deletedAt | LocalDateTime? | - | 撤销时间 |

**业务规则：**
- 注册需要有效邀请链接
- 每个邀请只能使用一次
- 撤销后不可使用
- 用户表的 `registration_invite_id` 关联到邀请

---

### 2.6 SiteSettings (站点设置)

| 字段 | 类型 | 约束 | 说明 |
|------|------|------|------|
| settingKey | String | PK | 设置键 |
| settingValue | String | DEFAULT '' | 设置值 |
| updatedAt | LocalDateTime | DEFAULT NOW | 更新时间 |

**预设键值：**
- `site_name`: 站点名称 (默认 "Edgechat")
- `site_icon_url`: 站点图标 URL

---

### 2.7 PendingR2Delete (R2 删除重试队列)

| 字段 | 类型 | 约束 | 说明 |
|------|------|------|------|
| objectKey | String | PK | R2 对象 key |
| retryCount | Int | DEFAULT 0 | 重试次数 |
| nextRetryAt | LocalDateTime | DEFAULT NOW | 下次重试时间 |
| lastError | String | DEFAULT '' | 最近错误信息 |
| createdAt | LocalDateTime | DEFAULT NOW | 创建时间 |
| updatedAt | LocalDateTime | DEFAULT NOW | 更新时间 |

**业务规则：**
- R2 删除失败时入队
- 指数退避重试: 2^retryCount 分钟，最大 24 小时
- 重试前检查对象是否仍被引用
- 最大重试次数由 `R2_DELETE_MAX_RETRY` 控制 (默认 8)

---

### 2.8 Session (KV 存储，非数据库表)

| 字段 | 类型 | 说明 |
|------|------|------|
| token | String | KV Key, base64url 编码的 32 字节随机数 |
| userId | Long | 用户 ID |
| username | String | 用户名 |
| displayName | String | 显示名称 |
| avatarUrl | String | 头像 URL (/files/...) |
| isAdmin | Boolean | 是否管理员 |
| sessionVersion | Int | 会话版本 |

**业务规则：**
- TTL: 7 天 (604800 秒)
- 每次请求验证 session_version 与 DB 是否一致
- 不一致则删除 session，要求重新登录

---

## 3. 实体关系图 (ER Diagram)

```
┌──────────┐     ┌──────────────────┐     ┌──────────┐
│   User   │────▶│  ChannelMember   │◀────│ Channel  │
│          │  N  │                  │  N   │          │
└────┬─────┘     └──────────────────┘     └────┬─────┘
     │                                        │
     │ 1                                      │ 1
     │                                        │
     ▼ N                                      ▼ N
┌──────────────────┐               ┌──────────────────┐
│ RegistrationInvite│               │     Message      │
│                  │               │                  │
└──────────────────┘               └──────────────────┘

┌──────────────┐        ┌──────────────────┐
│ SiteSettings │        │ PendingR2Delete  │
└──────────────┘        └──────────────────┘

┌──────────────┐
│   Session    │  (Redis KV, 非数据库)
└──────────────┘
```

---

## 4. 核心领域关系说明

### 4.1 用户 → 频道 (多对多)

通过 `ChannelMember` 中间表关联：
- 一个用户可以加入多个频道
- 一个频道可以有多个成员
- 成员角色: `owner` (群主) / `member` (普通成员)

### 4.2 用户 → 私信 (多对多)

通过 `Channel` (kind=dm) + `ChannelMember` 实现：
- DM 频道的 `dmKey` = 两用户 ID 排序后冒号连接 (如 "1:2")
- 每个 DM 频道恰好有 2 个成员
- `ensureDmChannel()` 保证同一对用户只有一个 DM 频道

### 4.3 频道 → 消息 (一对多)

- 一个频道可以有多条消息
- 消息按 `id` 降序分页，返回时反转
- 消息可包含附件 (attachment_key 关联 R2 对象)

### 4.4 用户 → 消息 (一对多)

- 一个用户可以发送多条消息
- 硬删除用户时，其消息也会被删除

### 4.5 管理员 → 注册邀请 (一对多)

- 管理员创建邀请链接
- 邀请被消费后关联到注册用户

### 4.6 文件附件 (跨实体)

附件通过 R2 key 关联，存在于多个实体中：
- `User.avatarKey` → 用户头像
- `Channel.avatarKey` → 频道头像
- `Message.attachmentKey` → 消息附件

GC 硬删除时检查 R2 key 是否仍被引用，避免误删。

---

## 5. PostgreSQL 迁移 DDL (预览)

```sql
CREATE TABLE users (
  id BIGSERIAL PRIMARY KEY,
  username VARCHAR(255) NOT NULL UNIQUE,
  display_name VARCHAR(255) NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  password_salt VARCHAR(255) NOT NULL,
  avatar_key VARCHAR(512),
  registration_invite_id BIGINT UNIQUE,
  is_disabled BOOLEAN NOT NULL DEFAULT FALSE,
  is_admin BOOLEAN NOT NULL DEFAULT FALSE,
  session_version INTEGER NOT NULL DEFAULT 0,
  created_at TIMESTAMP NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMP NOT NULL DEFAULT NOW(),
  deleted_at TIMESTAMP
);

CREATE TABLE channels (
  id BIGSERIAL PRIMARY KEY,
  name VARCHAR(255) NOT NULL UNIQUE,
  description TEXT NOT NULL DEFAULT '',
  avatar_key VARCHAR(512),
  kind VARCHAR(20) NOT NULL CHECK (kind IN ('public', 'private', 'dm')),
  dm_key VARCHAR(255) UNIQUE,
  created_by BIGINT REFERENCES users(id),
  created_at TIMESTAMP NOT NULL DEFAULT NOW(),
  deleted_at TIMESTAMP
);

CREATE TABLE channel_members (
  channel_id BIGINT NOT NULL REFERENCES channels(id),
  user_id BIGINT NOT NULL REFERENCES users(id),
  role VARCHAR(20) NOT NULL DEFAULT 'member' CHECK (role IN ('owner', 'member')),
  invited_by BIGINT REFERENCES users(id),
  joined_at TIMESTAMP NOT NULL DEFAULT NOW(),
  PRIMARY KEY (channel_id, user_id)
);

CREATE TABLE messages (
  id BIGSERIAL PRIMARY KEY,
  channel_id BIGINT NOT NULL REFERENCES channels(id),
  sender_id BIGINT NOT NULL REFERENCES users(id),
  content TEXT NOT NULL DEFAULT '',
  attachment_key VARCHAR(512),
  attachment_name VARCHAR(512),
  attachment_type VARCHAR(255),
  attachment_size BIGINT,
  created_at TIMESTAMP NOT NULL DEFAULT NOW(),
  deleted_at TIMESTAMP
);

CREATE TABLE site_settings (
  setting_key VARCHAR(255) PRIMARY KEY,
  setting_value TEXT NOT NULL DEFAULT '',
  updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE registration_invites (
  id BIGSERIAL PRIMARY KEY,
  token VARCHAR(255) NOT NULL UNIQUE,
  note TEXT NOT NULL DEFAULT '',
  created_by BIGINT REFERENCES users(id),
  consumed_by_user_id BIGINT REFERENCES users(id),
  created_at TIMESTAMP NOT NULL DEFAULT NOW(),
  consumed_at TIMESTAMP,
  deleted_at TIMESTAMP
);

CREATE TABLE pending_r2_delete (
  object_key VARCHAR(512) PRIMARY KEY,
  retry_count INTEGER NOT NULL DEFAULT 0,
  next_retry_at TIMESTAMP NOT NULL DEFAULT NOW(),
  last_error TEXT NOT NULL DEFAULT '',
  created_at TIMESTAMP NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

-- Indexes
CREATE INDEX idx_messages_channel_created ON messages(channel_id, id DESC);
CREATE INDEX idx_messages_sender_created ON messages(sender_id, id DESC);
CREATE INDEX idx_channels_kind ON channels(kind, id DESC);
CREATE INDEX idx_users_username ON users(username);
CREATE INDEX idx_registration_invites_active ON registration_invites(created_at DESC, deleted_at, consumed_at);
CREATE INDEX idx_pending_r2_delete_next_retry ON pending_r2_delete(next_retry_at, retry_count);

-- Initial data
INSERT INTO site_settings (setting_key, setting_value) VALUES ('site_name', 'Edgechat')
  ON CONFLICT (setting_key) DO NOTHING;
INSERT INTO site_settings (setting_key, setting_value) VALUES ('site_icon_url', '')
  ON CONFLICT (setting_key) DO NOTHING;
```

---

## 6. SQLite → PostgreSQL 语法差异速查

| SQLite | PostgreSQL | 说明 |
|--------|-----------|------|
| `INTEGER PRIMARY KEY AUTOINCREMENT` | `BIGSERIAL PRIMARY KEY` | 自增主键 |
| `INSERT OR IGNORE` | `INSERT ... ON CONFLICT DO NOTHING` | 忽略冲突插入 |
| `ON CONFLICT(column) DO UPDATE SET` | `ON CONFLICT(column) DO UPDATE SET` | UPSERT (语法相同) |
| `datetime('now')` | `NOW()` / `CURRENT_TIMESTAMP` | 当前时间 |
| `datetime('now', '-N day')` | `NOW() - INTERVAL 'N day'` | 时间偏移 |
| `datetime('now', '+N minutes')` | `NOW() + INTERVAL 'N minutes'` | 时间偏移 |
| `GROUP_CONCAT(col, sep)` | `STRING_AGG(col, sep)` | 字符串聚合 |
| `NULLS LAST` | `NULLS LAST` | 排序 (语法相同) |
| `PRAGMA foreign_keys = ON` | 默认启用 | 外键约束 |
| `LIMIT ?` | `LIMIT ?` | 分页 (语法相同) |
| `COALESCE(?, col)` | `COALESCE(?, col)` | 空值处理 (语法相同) |
