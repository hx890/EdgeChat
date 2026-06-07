package com.edgechat.repository.impl;

import com.edgechat.domain.Channel;
import com.edgechat.repository.ChannelRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.Statement;
import java.sql.Types;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class ChannelRepositoryImpl implements ChannelRepository {

    private final JdbcTemplate jdbc;

    private final RowMapper<Channel> rowMapper = (rs, rowNum) -> {
        Channel c = new Channel();
        c.setId(rs.getLong("id"));
        c.setName(rs.getString("name"));
        c.setDescription(rs.getString("description"));
        c.setAvatarKey(rs.getString("avatar_key"));
        c.setKind(Channel.ChannelKind.fromApiValue(rs.getString("kind")));
        c.setDmKey(rs.getString("dm_key"));
        var createdBy = rs.getObject("created_by");
        c.setCreatedBy(createdBy != null ? ((Number) createdBy).longValue() : null);
        c.setCreatedAt(TimestampHelper.getLocalDateTime(rs, "created_at"));
        c.setDeletedAt(TimestampHelper.getLocalDateTime(rs, "deleted_at"));
        return c;
    };

    @Override
    public Optional<Channel> findById(Long channelId) {
        var results = jdbc.query("SELECT * FROM channels WHERE id = ? AND deleted_at IS NULL", rowMapper, channelId);
        return results.stream().findFirst();
    }

    @Override
    public Optional<Channel> findByIdAndKind(Long channelId, String kind) {
        var results = jdbc.query("SELECT * FROM channels WHERE id = ? AND kind = ? AND deleted_at IS NULL", rowMapper, channelId, kind);
        return results.stream().findFirst();
    }

    @Override
    public Optional<Channel> findDmByDmKey(String dmKey) {
        var results = jdbc.query("SELECT * FROM channels WHERE dm_key = ? AND deleted_at IS NULL", rowMapper, dmKey);
        return results.stream().findFirst();
    }

    @Override
    public Channel save(Channel channel) {
        var keyHolder = new GeneratedKeyHolder();
        jdbc.update(conn -> {
            var ps = conn.prepareStatement(
                    "INSERT INTO channels (name, description, avatar_key, kind, dm_key, created_by) VALUES (?, ?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, channel.getName());
            ps.setString(2, channel.getDescription());
            ps.setString(3, channel.getAvatarKey());
            ps.setString(4, channel.getKind().toApiValue());
            ps.setString(5, channel.getDmKey());
            if (channel.getCreatedBy() != null) {
                ps.setLong(6, channel.getCreatedBy());
            } else {
                ps.setNull(6, Types.INTEGER);
            }
            return ps;
        }, keyHolder);
        if (keyHolder.getKey() != null) {
            channel.setId(keyHolder.getKey().longValue());
        }
        return channel;
    }

    @Override
    public void softDelete(Long channelId) {
        jdbc.update("UPDATE channels SET deleted_at = datetime('now') WHERE id = ? AND deleted_at IS NULL", channelId);
    }

    @Override
    public List<Channel> findAccessibleChannels(Long userId) {
        return jdbc.query(
                "SELECT DISTINCT c.* FROM channels c LEFT JOIN channel_members cm ON c.id = cm.channel_id WHERE c.deleted_at IS NULL AND (c.kind = 'public' OR cm.user_id = ?) ORDER BY c.kind ASC, c.name ASC",
                rowMapper, userId);
    }

    @Override
    public List<Channel> findDmsByUserId(Long userId) {
        return jdbc.query(
                "SELECT c.* FROM channels c INNER JOIN channel_members cm ON c.id = cm.channel_id WHERE c.kind = 'dm' AND cm.user_id = ? AND c.deleted_at IS NULL ORDER BY c.id DESC",
                rowMapper, userId);
    }

    @Override
    public List<Channel> findAllPublicAndPrivate() {
        return jdbc.query("SELECT * FROM channels WHERE kind IN ('public', 'private') AND deleted_at IS NULL ORDER BY kind ASC, name ASC", rowMapper);
    }

    @Override
    public List<Channel> findAllDms() {
        return jdbc.query("SELECT * FROM channels WHERE kind = 'dm' AND deleted_at IS NULL ORDER BY id DESC", rowMapper);
    }

    @Override
    public void update(Long channelId, String name, String description, String avatarKey) {
        jdbc.update("UPDATE channels SET name = ?, description = ?, avatar_key = ? WHERE id = ? AND deleted_at IS NULL", name, description, avatarKey, channelId);
    }
}
