package com.edgechat.repository.impl;

import com.edgechat.domain.RegistrationInvite;
import com.edgechat.repository.RegistrationInviteRepository;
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
public class RegistrationInviteRepositoryImpl implements RegistrationInviteRepository {

    private final JdbcTemplate jdbc;

    private final RowMapper<RegistrationInvite> rowMapper = (rs, rowNum) -> {
        RegistrationInvite ri = new RegistrationInvite();
        ri.setId(rs.getLong("id"));
        ri.setToken(rs.getString("token"));
        ri.setNote(rs.getString("note"));
        var createdBy = rs.getObject("created_by");
        ri.setCreatedBy(createdBy != null ? ((Number) createdBy).longValue() : null);
        var consumedBy = rs.getObject("consumed_by_user_id");
        ri.setConsumedByUserId(consumedBy != null ? ((Number) consumedBy).longValue() : null);
        ri.setCreatedAt(TimestampHelper.getLocalDateTime(rs, "created_at"));
        ri.setConsumedAt(TimestampHelper.getLocalDateTime(rs, "consumed_at"));
        ri.setDeletedAt(TimestampHelper.getLocalDateTime(rs, "deleted_at"));
        return ri;
    };

    @Override
    public Optional<RegistrationInvite> findByToken(String token) {
        var results = jdbc.query("SELECT * FROM registration_invites WHERE token = ?", rowMapper, token);
        return results.stream().findFirst();
    }

    @Override
    public List<RegistrationInvite> findAll() {
        return jdbc.query("SELECT * FROM registration_invites ORDER BY created_at DESC", rowMapper);
    }

    @Override
    public RegistrationInvite save(RegistrationInvite invite) {
        var keyHolder = new GeneratedKeyHolder();
        jdbc.update(conn -> {
            var ps = conn.prepareStatement(
                    "INSERT INTO registration_invites (token, note, created_by) VALUES (?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, invite.getToken());
            ps.setString(2, invite.getNote());
            if (invite.getCreatedBy() != null) {
                ps.setLong(3, invite.getCreatedBy());
            } else {
                ps.setNull(3, java.sql.Types.INTEGER);
            }
            return ps;
        }, keyHolder);
        if (keyHolder.getKey() != null) {
            invite.setId(keyHolder.getKey().longValue());
        }
        return invite;
    }

    @Override
    public void markConsumed(Long inviteId, Long userId) {
        jdbc.update(
                "UPDATE registration_invites SET consumed_by_user_id = ?, consumed_at = datetime('now') WHERE id = ? AND consumed_at IS NULL AND deleted_at IS NULL",
                userId, inviteId);
    }

    @Override
    public void softDelete(Long inviteId) {
        jdbc.update("UPDATE registration_invites SET deleted_at = datetime('now') WHERE id = ? AND deleted_at IS NULL", inviteId);
    }
}
