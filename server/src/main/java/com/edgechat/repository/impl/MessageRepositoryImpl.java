package com.edgechat.repository.impl;

import com.edgechat.domain.Message;
import com.edgechat.repository.MessageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class MessageRepositoryImpl implements MessageRepository {

    private final JdbcTemplate jdbc;

    private final RowMapper<Message> rowMapper = (rs, rowNum) -> {
        Message m = new Message();
        m.setId(rs.getLong("id"));
        m.setChannelId(rs.getLong("channel_id"));
        var senderId = rs.getObject("sender_id");
        m.setSenderId(senderId != null ? ((Number) senderId).longValue() : null);
        m.setContent(rs.getString("content"));
        m.setAttachmentKey(rs.getString("attachment_key"));
        m.setAttachmentName(rs.getString("attachment_name"));
        m.setAttachmentType(rs.getString("attachment_type"));
        var attachmentSize = rs.getObject("attachment_size");
        m.setAttachmentSize(attachmentSize != null ? ((Number) attachmentSize).longValue() : null);
        m.setCreatedAt(TimestampHelper.getLocalDateTime(rs, "created_at"));
        m.setDeletedAt(TimestampHelper.getLocalDateTime(rs, "deleted_at"));
        return m;
    };

    @Override
    public Optional<Message> findById(Long messageId) {
        var results = jdbc.query("SELECT * FROM messages WHERE id = ? AND deleted_at IS NULL", rowMapper, messageId);
        return results.stream().findFirst();
    }

    @Override
    public List<Message> findByChannelId(Long channelId, Long beforeId, int limit) {
        return jdbc.query(
                "SELECT * FROM messages WHERE channel_id = ? AND deleted_at IS NULL AND (? IS NULL OR id < ?) ORDER BY id DESC LIMIT ?",
                rowMapper, channelId, beforeId, beforeId, limit);
    }

    @Override
    public Message save(Message message) {
        var keyHolder = new GeneratedKeyHolder();
        jdbc.update(conn -> {
            var ps = conn.prepareStatement(
                    "INSERT INTO messages (channel_id, sender_id, content, attachment_key, attachment_name, attachment_type, attachment_size) VALUES (?, ?, ?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, message.getChannelId());
            if (message.getSenderId() != null) {
                ps.setLong(2, message.getSenderId());
            } else {
                ps.setNull(2, Types.INTEGER);
            }
            ps.setString(3, message.getContent());
            ps.setString(4, message.getAttachmentKey());
            ps.setString(5, message.getAttachmentName());
            ps.setString(6, message.getAttachmentType());
            if (message.getAttachmentSize() != null) {
                ps.setLong(7, message.getAttachmentSize());
            } else {
                ps.setNull(7, Types.INTEGER);
            }
            return ps;
        }, keyHolder);
        if (keyHolder.getKey() != null) {
            message.setId(keyHolder.getKey().longValue());
        }
        return message;
    }

    @Override
    public void softDeleteExpired(int retentionDays, int batchSize) {
        String cutoff = LocalDateTime.now().minusDays(retentionDays).toString();
        jdbc.update(
                "DELETE FROM messages WHERE id IN (SELECT id FROM messages WHERE deleted_at IS NOT NULL AND deleted_at < ? LIMIT ?)",
                cutoff, batchSize);
    }

    @Override
    public long countByChannelId(Long channelId) {
        var count = jdbc.queryForObject("SELECT COUNT(*) FROM messages WHERE channel_id = ? AND deleted_at IS NULL", Long.class, channelId);
        return count != null ? count : 0L;
    }
}
