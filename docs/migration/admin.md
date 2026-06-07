# Admin 接口迁移报告

> Phase 4.6 - 管理员接口迁移
> 迁移日期: 2026-05-16

---

## 迁移范围

16 个管理员端点全部迁移 ✅

| 端点 | 状态 |
|------|------|
| GET /api/admin/overview | ✅ |
| GET /api/admin/site-settings | ✅ |
| PATCH /api/admin/site-settings | ✅ |
| GET /api/admin/register-links | ✅ |
| POST /api/admin/register-links | ✅ |
| DELETE /api/admin/register-links/:id | ✅ |
| GET /api/admin/users | ✅ |
| POST /api/admin/users | ✅ |
| PATCH /api/admin/users/:id | ✅ |
| POST /api/admin/users/:id/reset-password | ✅ |
| DELETE /api/admin/users/:id | ✅ |
| GET /api/admin/channels | ✅ |
| DELETE /api/admin/channels/:id | ✅ |
| GET /api/admin/dms | ✅ |
| GET /api/admin/messages/search | ✅ |
| GET /api/admin/rooms/:kind/:roomId/messages | ✅ |

---

## 关键实现

### AdminServiceImpl
- `searchMessages()`: 动态 SQL 构建查询，支持 keyword/channelId/userId/kind 过滤
- `createUser()`: PBKDF2 哈希密码，捕获 DataIntegrityViolationException 处理用户名冲突
- `createRegisterLink()`: PasswordUtil.generateInviteToken() 生成 24 字节 token

### SecurityConfig
- `/api/admin/**` 需要 `ROLE_ADMIN` 权限
- AuthFilter 中根据 `isAdmin` 动态添加 `ROLE_ADMIN` authority

---

## 差异

| Workers | Java | 影响 |
|---------|------|------|
| adminMiddleware 手动检查 | Spring Security hasAuthority | ✅ 更标准 |
| D1 动态 SQL | JdbcTemplate 动态 SQL | ✅ 等价 |

---

## 风险点

1. **搜索消息性能**: 无索引的全表扫描可能较慢。缓解：添加 pg_trgm 扩展或全文搜索索引
2. **管理员创建用户**: 用户名冲突检测依赖异常消息。缓解：可改用先查询再插入

---

## 回滚方案

Workers 代码未修改。Admin 接口可独立禁用。
