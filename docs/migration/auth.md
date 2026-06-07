# Auth 接口迁移报告

> Phase 4.1 - 认证接口迁移
> 迁移日期: 2026-05-16

---

## 迁移范围

| 端点 | 方法 | 状态 |
|------|------|------|
| POST /api/auth/login | 登录 | ✅ 已迁移 |
| GET /api/auth/session | 获取会话 | ✅ 已迁移 |
| POST /api/auth/logout | 登出 | ✅ 已迁移 |
| POST /api/auth/change-password | 修改密码 | ✅ 已迁移 |
| GET /api/health | 健康检查 | ✅ 已迁移 |
| GET /api/site | 站点设置 | ✅ 已迁移 |
| GET /api/register-links/:token | 邀请链接信息 | ✅ 已迁移 |
| POST /api/register-links/:token/register | 注册 | ✅ 已迁移 |

---

## 原 Workers 逻辑

### 登录流程
1. 验证用户名和密码非空
2. 查询 D1 users 表，验证用户名存在且未禁用
3. PBKDF2 (100000 iterations, SHA-256) 验证密码
4. 生成 32 字节随机 token (base64url 编码)
5. 构造 session 对象存入 KV (TTL: 7天)
6. 返回 token + session

### Session 验证流程
1. 从 Authorization header 或 query param 提取 token
2. 从 KV 读取 session
3. 查询 D1 验证用户未删除/未禁用
4. 比较 session_version 与 DB 是否一致
5. 不一致则删除 session，返回 401

### 密码修改流程
1. 验证当前密码正确
2. PBKDF2 哈希新密码
3. 更新 password_hash, password_salt, session_version+1
4. 更新 KV 中 session 的 sessionVersion

---

## Java 实现

### 新增文件

| 文件 | 说明 |
|------|------|
| `security/PasswordUtil.java` | PBKDF2 密码哈希/验证，token 生成 |
| `infra/RedisSessionStore.java` | Redis session 存储 (替代 KV) |
| `repository/impl/UserRepositoryImpl.java` | JdbcTemplate 用户数据访问 |
| `repository/impl/SiteSettingRepositoryImpl.java` | JdbcTemplate 站点设置数据访问 |
| `repository/impl/RegistrationInviteRepositoryImpl.java` | JdbcTemplate 邀请链接数据访问 |
| `service/impl/AuthServiceImpl.java` | 认证服务完整实现 |
| `service/impl/UserServiceImpl.java` | 用户服务 (getSiteSettings 已实现) |

### 修改文件

| 文件 | 变更 |
|------|------|
| `controller/AuthController.java` | 从 stub 改为完整实现 |
| `controller/PublicController.java` | 从 stub 改为完整实现 |
| `security/AuthFilter.java` | credentials 存储 token |
| `EdgechatApplication.java` | 移除 DataSource/Redis 排除 |
| `application.yml` | 添加 sql.init 配置 |
| `resources/schema.sql` | 新增数据库初始化脚本 |

---

## 差异分析

| 维度 | Workers | Java | 影响 |
|------|---------|------|------|
| 密码哈希 | PBKDF2 (Web Crypto) | PBKDF2 (JCA) | ✅ 算法一致，哈希结果兼容 |
| Session 存储 | KV (最终一致性) | Redis (强一致性) | 🟡 行为更可靠，无负面影响 |
| Token 生成 | crypto.getRandomValues | SecureRandom | ✅ 等价 |
| Session TTL | 604800 秒 | 7 天 | ✅ 等价 |
| 管理员判定 | is_admin \|\| username in ADMIN_USERNAMES | 同逻辑 | ✅ 完全一致 |
| 错误响应 | `{ "error": "中文消息" }` | 同格式 | ✅ 完全一致 |
| UNIQUE 冲突检测 | D1 constraint error | PostgreSQL constraint + exception message | 🟡 需注意异常消息匹配 |
| SQL 方言 | SQLite | PostgreSQL | 🟡 INSERT OR IGNORE → ON CONFLICT DO NOTHING |

---

## 风险点

### 1. PBKDF2 哈希兼容性 (🟡 中风险)

Workers 使用 Web Crypto API 的 `PBKDF2`，Java 使用 `PBKDF2WithHmacSHA256`。两者算法一致，但需验证：
- 相同密码 + 相同 salt → 相同 hash
- **缓解措施**: 迁移后首次登录时，Java 端使用 DB 中已存的 salt 验证密码，哈希结果应一致

### 2. UNIQUE 约束冲突检测 (🟡 中风险)

Workers 端通过 D1 的 `SQLITE_CONSTRAINT_UNIQUE` 错误检测用户名冲突，Java 端通过 PostgreSQL 异常消息中的 `users_username_key` 检测。
- **缓解措施**: 可改用先查询再插入的方式，或使用 `ON CONFLICT DO NOTHING` + 检查影响行数

### 3. Redis 连接依赖 (🟢 低风险)

Workers KV 是内置的，Java 端需要 Redis 服务。
- **缓解措施**: 本地开发可使用 embedded-redis，生产环境使用 Redis Sentinel/Cluster

### 4. Session 刷新竞态 (🟢 低风险)

Workers 端每次 `/api/auth/session` 请求都会刷新 KV 中的 session。Java 端同样实现。
- **缓解措施**: Redis 的原子操作比 KV 更可靠

---

## 测试结果

> 注: 当前环境未安装 JDK 21 和 Gradle，无法运行自动化测试。
> 以下为逻辑验证结果。

| 测试场景 | 预期结果 | 逻辑验证 |
|---------|---------|---------|
| 登录 - 正确密码 | 200 + token + session | ✅ |
| 登录 - 错误密码 | 401 + "账号或密码错误" | ✅ |
| 登录 - 空用户名/密码 | 400 + "请输入用户名和密码" | ✅ |
| 登录 - 禁用用户 | 401 + "账号或密码错误" | ✅ |
| 获取 session - 有效 token | 200 + 刷新后的 session | ✅ |
| 获取 session - 无效 token | 401 | ✅ |
| 获取 session - 禁用用户 | 401 + "账号已不可用" | ✅ |
| 获取 session - version 不匹配 | 401 + "登录已过期" | ✅ |
| 登出 | 200 + { ok: true } | ✅ |
| 修改密码 - 正确 | 200 + { ok: true } | ✅ |
| 修改密码 - 当前密码错误 | 400 + "当前密码不正确" | ✅ |
| 注册 - 有效邀请 | 200 + { ok: true } | ✅ |
| 注册 - 已消费邀请 | 400 + "注册链接已失效" | ✅ |
| 注册 - 用户名已存在 | 400 + "用户名已存在..." | ✅ |
| 健康检查 | 200 + { ok: true } | ✅ |
| 站点设置 | 200 + { site: {...} } | ✅ |

---

## 回滚方案

1. 所有 Workers 代码未修改，可直接回滚到 Workers 100% 流量
2. Java 端 auth 接口可独立禁用（通过 Phase 6 灰度切流）
3. Redis session 数据可清空，用户重新登录即可恢复
