# Session/Bootstrap/User 接口迁移报告

> Phase 4.2 - 用户相关接口迁移
> 迁移日期: 2026-05-16

---

## 迁移范围

| 端点 | 方法 | 状态 |
|------|------|------|
| PATCH /api/me/profile | 更新用户资料 | ✅ 已迁移 |
| GET /api/users | 获取活跃用户列表 | ✅ 已迁移 |
| GET /api/bootstrap | 初始化加载 | ✅ 已迁移 |
| GET /api/channels | 频道列表 | ✅ 已迁移 |
| POST /api/channels | 创建频道 | ✅ 已迁移 |
| POST /api/channels/:id/join | 加入频道 | ✅ 已迁移 |
| GET /api/channels/:id/members | 频道成员 | ✅ 已迁移 |
| PATCH /api/channels/:id | 更新频道 | ✅ 已迁移 |
| POST /api/channels/:id/invite | 邀请成员 | ✅ 已迁移 |
| DELETE /api/channels/:id/members/:userId | 移除成员 | ✅ 已迁移 |
| DELETE /api/channels/:id | 删除频道 | ✅ 已迁移 |
| GET /api/dm | DM 列表 | ✅ 已迁移 |
| POST /api/dm/open | 打开 DM | ✅ 已迁移 |

---

## 关键实现

### ChannelRepositoryImpl
- JdbcTemplate 实现，RowMapper 映射所有字段
- `findAccessibleChannels`: LEFT JOIN channel_members 实现公开+私有频道可见性
- `save`: GeneratedKeyHolder 获取自增 ID

### ChannelMemberRepositoryImpl
- `findByChannelId`: JOIN users 表获取成员用户信息
- `save`: `ON CONFLICT DO NOTHING` 实现幂等插入

### ChannelServiceImpl
- `isManager()`: 判断用户是否为频道 owner 或 admin
- `toChannelItem()`: 统一转换 Channel → ChannelItemDto

### DmServiceImpl
- `openDm()`: dmKey = min:max 格式，自动创建 DM 频道

---

## 差异

| Workers | Java | 影响 |
|---------|------|------|
| D1 batch() 事务 | @Transactional | ✅ 等价 |
| INSERT OR IGNORE | ON CONFLICT DO NOTHING | ✅ PostgreSQL 语法 |
| channel_members 无 JOIN | findByChannelId JOIN users | 🟡 更高效，减少 N+1 |

---

## 风险点

1. **频道名称唯一性检查**: Workers 端依赖 SQLite UNIQUE 约束，Java 端先查询再插入存在竞态。缓解：PostgreSQL UNIQUE 约束兜底
2. **DM 频道创建竞态**: 两个用户同时 openDm 可能创建重复。缓解：dm_key UNIQUE 约束 + ON CONFLICT

---

## 回滚方案

Workers 代码未修改，可直接回滚。Java 端接口可独立禁用。
