package com.edgechat.repository.impl;

import com.edgechat.domain.User;
import com.edgechat.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.Statement;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class UserRepositoryImpl implements UserRepository {

    private final JdbcTemplate jdbc;

    private final RowMapper<User> rowMapper = (rs, rowNum) -> {
        User u = new User();
        u.setId(rs.getLong("id"));
        u.setUsername(rs.getString("username"));
        u.setDisplayName(rs.getString("display_name"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setPasswordSalt(rs.getString("password_salt"));
        u.setAvatarKey(rs.getString("avatar_key"));
        var regInviteId = rs.getObject("registration_invite_id");
        u.setRegistrationInviteId(regInviteId != null ? ((Number) regInviteId).longValue() : null);
        u.setIsDisabled(rs.getBoolean("is_disabled"));
        u.setIsAdmin(rs.getBoolean("is_admin"));
        u.setSessionVersion(rs.getInt("session_version"));
        u.setCreatedAt(TimestampHelper.getLocalDateTime(rs, "created_at"));
        u.setUpdatedAt(TimestampHelper.getLocalDateTime(rs, "updated_at"));
        u.setDeletedAt(TimestampHelper.getLocalDateTime(rs, "deleted_at"));
        return u;
    };

    private final RowMapper<User> briefRowMapper = (rs, rowNum) -> {
        User u = new User();
        u.setId(rs.getLong("id"));
        u.setUsername(rs.getString("username"));
        u.setDisplayName(rs.getString("display_name"));
        u.setAvatarKey(rs.getString("avatar_key"));
        return u;
    };

    @Override
    public Optional<User> findById(Long id) {
        var results = jdbc.query("SELECT * FROM users WHERE id = ? AND deleted_at IS NULL", rowMapper, id);
        return results.stream().findFirst();
    }

    @Override
    public Optional<User> findByUsername(String username) {
        var results = jdbc.query("SELECT * FROM users WHERE username = ? AND deleted_at IS NULL", rowMapper, username);
        return results.stream().findFirst();
    }

    @Override
    public List<User> findActiveUsersExclude(Long excludeUserId) {
        return jdbc.query(
                "SELECT id, username, display_name, avatar_key FROM users WHERE deleted_at IS NULL AND is_disabled = 0 AND id != ? ORDER BY display_name ASC",
                briefRowMapper, excludeUserId);
    }

    @Override
    public boolean isActiveById(Long userId) {
        var count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM users WHERE id = ? AND deleted_at IS NULL AND is_disabled = 0",
                Integer.class, userId);
        return count != null && count > 0;
    }

    @Override
    public User save(User user) {
        var keyHolder = new GeneratedKeyHolder();
        jdbc.update(conn -> {
            var ps = conn.prepareStatement(
                    "INSERT INTO users (username, display_name, password_hash, password_salt, avatar_key, registration_invite_id, is_disabled, is_admin) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getDisplayName());
            ps.setString(3, user.getPasswordHash());
            ps.setString(4, user.getPasswordSalt());
            ps.setString(5, user.getAvatarKey());
            if (user.getRegistrationInviteId() != null) {
                ps.setLong(6, user.getRegistrationInviteId());
            } else {
                ps.setNull(6, java.sql.Types.INTEGER);
            }
            ps.setBoolean(7, Boolean.TRUE.equals(user.getIsDisabled()));
            ps.setBoolean(8, Boolean.TRUE.equals(user.getIsAdmin()));
            return ps;
        }, keyHolder);
        if (keyHolder.getKey() != null) {
            user.setId(keyHolder.getKey().longValue());
        }
        return user;
    }

    @Override
    public void updatePassword(Long userId, String passwordHash, String passwordSalt) {
        jdbc.update(
                "UPDATE users SET password_hash = ?, password_salt = ?, session_version = session_version + 1, updated_at = datetime('now') WHERE id = ? AND deleted_at IS NULL",
                passwordHash, passwordSalt, userId);
    }

    @Override
    public void bumpSessionVersion(Long userId) {
        jdbc.update("UPDATE users SET session_version = session_version + 1, updated_at = datetime('now') WHERE id = ?", userId);
    }

    @Override
    public void updateProfile(Long userId, String displayName, String avatarKey) {
        jdbc.update(
                "UPDATE users SET display_name = ?, avatar_key = COALESCE(?, avatar_key), updated_at = datetime('now') WHERE id = ?",
                displayName, avatarKey, userId);
    }

    @Override
    public void softDelete(Long userId) {
        jdbc.update(
                "UPDATE users SET deleted_at = datetime('now'), is_disabled = 1, session_version = session_version + 1, updated_at = datetime('now') WHERE id = ?",
                userId);
    }

    @Override
    public void updateDisabled(Long userId, boolean isDisabled, String displayName, boolean bumpVersion) {
        int bump = isDisabled ? 1 : 0;
        jdbc.update(
                "UPDATE users SET is_disabled = ?, display_name = COALESCE(?, display_name), session_version = session_version + ?, updated_at = datetime('now') WHERE id = ? AND deleted_at IS NULL",
                isDisabled ? 1 : 0, displayName, bump, userId);
    }

    @Override
    public List<User> findAllNotDeleted() {
        return jdbc.query("SELECT * FROM users WHERE deleted_at IS NULL ORDER BY created_at DESC", rowMapper);
    }
}
