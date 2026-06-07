package com.edgechat.config;

import com.edgechat.domain.RegistrationInvite;
import com.edgechat.domain.User;
import com.edgechat.repository.RegistrationInviteRepository;
import com.edgechat.repository.UserRepository;
import com.edgechat.security.PasswordUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final RegistrationInviteRepository inviteRepository;
    private final JdbcTemplate jdbc;

    @Override
    public void run(String... args) {
        migrateChannelMembersRole();
        seedAdminIfEmpty();
        seedInviteIfEmpty();
    }

    private void migrateChannelMembersRole() {
        try {
            var checkResult = jdbc.queryForObject(
                    "SELECT sql FROM sqlite_master WHERE type='table' AND name='channel_members'",
                    String.class);
            if (checkResult != null && !checkResult.contains("'admin'")) {
                jdbc.execute("ALTER TABLE channel_members RENAME TO channel_members_old");
                jdbc.execute("CREATE TABLE channel_members (" +
                        "channel_id INTEGER NOT NULL REFERENCES channels(id)," +
                        "user_id INTEGER NOT NULL REFERENCES users(id)," +
                        "role TEXT NOT NULL DEFAULT 'member' CHECK (role IN ('owner', 'admin', 'member'))," +
                        "invited_by INTEGER REFERENCES users(id)," +
                        "joined_at TEXT NOT NULL DEFAULT (datetime('now'))," +
                        "PRIMARY KEY (channel_id, user_id))");
                jdbc.execute("INSERT INTO channel_members SELECT * FROM channel_members_old");
                jdbc.execute("DROP TABLE channel_members_old");
                log.info("已迁移 channel_members 表，添加 admin 角色");
            }
        } catch (Exception e) {
            log.warn("channel_members 迁移检查: {}", e.getMessage());
        }
    }

    private void seedAdminIfEmpty() {
        var admins = jdbc.queryForObject(
                "SELECT COUNT(*) FROM users WHERE is_admin = 1 AND deleted_at IS NULL", Integer.class);
        if (admins != null && admins > 0) {
            return;
        }

        String username = "admin";
        String password = "admin123";
        var hashResult = PasswordUtil.hashPassword(password);

        User user = new User();
        user.setUsername(username);
        user.setDisplayName("管理员");
        user.setPasswordHash(hashResult.hash());
        user.setPasswordSalt(hashResult.salt());
        user.setIsDisabled(false);
        user.setIsAdmin(true);

        try {
            userRepository.save(user);
            log.info("已创建默认管理员账号: {} / {}", username, password);
        } catch (Exception e) {
            log.warn("创建默认管理员失败: {}", e.getMessage());
        }
    }

    private void seedInviteIfEmpty() {
        var count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM registration_invites WHERE deleted_at IS NULL AND consumed_at IS NULL",
                Integer.class);
        if (count != null && count > 0) {
            return;
        }

        var adminOpt = jdbc.queryForObject(
                "SELECT id FROM users WHERE is_admin = 1 AND deleted_at IS NULL LIMIT 1",
                Long.class);
        if (adminOpt == null) {
            return;
        }

        String token = PasswordUtil.generateInviteToken();
        RegistrationInvite invite = new RegistrationInvite();
        invite.setToken(token);
        invite.setNote("初始注册邀请");
        invite.setCreatedBy(adminOpt);

        try {
            inviteRepository.save(invite);
            log.info("已创建初始注册邀请: /register/{}", token);
        } catch (Exception e) {
            log.warn("创建初始注册邀请失败: {}", e.getMessage());
        }
    }
}
