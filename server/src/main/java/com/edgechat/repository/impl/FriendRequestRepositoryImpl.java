package com.edgechat.repository.impl;

import com.edgechat.domain.FriendRequest;
import com.edgechat.repository.FriendRequestRepository;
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
public class FriendRequestRepositoryImpl implements FriendRequestRepository {

    private final JdbcTemplate jdbc;

    private final RowMapper<FriendRequest> rowMapper = (rs, rowNum) -> {
        FriendRequest fr = new FriendRequest();
        fr.setId(rs.getLong("id"));
        fr.setFromUserId(rs.getLong("from_user_id"));
        fr.setToUserId(rs.getLong("to_user_id"));
        fr.setStatus(rs.getString("status"));
        fr.setMessage(rs.getString("message"));
        fr.setCreatedAt(TimestampHelper.getLocalDateTime(rs, "created_at"));
        fr.setUpdatedAt(TimestampHelper.getLocalDateTime(rs, "updated_at"));
        return fr;
    };

    private final RowMapper<FriendRequest> rowMapperWithUsers = (rs, rowNum) -> {
        FriendRequest fr = rowMapper.mapRow(rs, rowNum);
        fr.setFromUsername(rs.getString("from_username"));
        fr.setFromDisplayName(rs.getString("from_display_name"));
        fr.setFromAvatarKey(rs.getString("from_avatar_key"));
        fr.setToUsername(rs.getString("to_username"));
        fr.setToDisplayName(rs.getString("to_display_name"));
        fr.setToAvatarKey(rs.getString("to_avatar_key"));
        return fr;
    };

    @Override
    public FriendRequest save(FriendRequest request) {
        var keyHolder = new GeneratedKeyHolder();
        jdbc.update(conn -> {
            var ps = conn.prepareStatement(
                    "INSERT INTO friend_requests (from_user_id, to_user_id, status, message) VALUES (?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, request.getFromUserId());
            ps.setLong(2, request.getToUserId());
            ps.setString(3, request.getStatus() != null ? request.getStatus() : "pending");
            ps.setString(4, request.getMessage() != null ? request.getMessage() : "");
            return ps;
        }, keyHolder);
        if (keyHolder.getKey() != null) {
            request.setId(keyHolder.getKey().longValue());
        }
        return request;
    }

    @Override
    public Optional<FriendRequest> findById(Long id) {
        var results = jdbc.query(
                "SELECT fr.*, u1.username AS from_username, u1.display_name AS from_display_name, u1.avatar_key AS from_avatar_key, u2.username AS to_username, u2.display_name AS to_display_name, u2.avatar_key AS to_avatar_key FROM friend_requests fr JOIN users u1 ON fr.from_user_id = u1.id JOIN users u2 ON fr.to_user_id = u2.id WHERE fr.id = ?",
                rowMapperWithUsers, id);
        return results.stream().findFirst();
    }

    @Override
    public Optional<FriendRequest> findPendingBetween(Long fromUserId, Long toUserId) {
        var results = jdbc.query(
                "SELECT * FROM friend_requests WHERE from_user_id = ? AND to_user_id = ? AND status = 'pending'",
                rowMapper, fromUserId, toUserId);
        return results.stream().findFirst();
    }

    @Override
    public boolean areFriends(Long userId1, Long userId2) {
        var count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM friend_requests WHERE ((from_user_id = ? AND to_user_id = ?) OR (from_user_id = ? AND to_user_id = ?)) AND status = 'accepted'",
                Integer.class, userId1, userId2, userId2, userId1);
        return count != null && count > 0;
    }

    @Override
    public List<FriendRequest> findIncoming(Long userId) {
        return jdbc.query(
                "SELECT fr.*, u1.username AS from_username, u1.display_name AS from_display_name, u1.avatar_key AS from_avatar_key, u2.username AS to_username, u2.display_name AS to_display_name, u2.avatar_key AS to_avatar_key FROM friend_requests fr JOIN users u1 ON fr.from_user_id = u1.id JOIN users u2 ON fr.to_user_id = u2.id WHERE fr.to_user_id = ? AND fr.status = 'pending' ORDER BY fr.created_at DESC",
                rowMapperWithUsers, userId);
    }

    @Override
    public List<FriendRequest> findOutgoing(Long userId) {
        return jdbc.query(
                "SELECT fr.*, u1.username AS from_username, u1.display_name AS from_display_name, u1.avatar_key AS from_avatar_key, u2.username AS to_username, u2.display_name AS to_display_name, u2.avatar_key AS to_avatar_key FROM friend_requests fr JOIN users u1 ON fr.from_user_id = u1.id JOIN users u2 ON fr.to_user_id = u2.id WHERE fr.from_user_id = ? AND fr.status = 'pending' ORDER BY fr.created_at DESC",
                rowMapperWithUsers, userId);
    }

    @Override
    public List<FriendRequest> findFriends(Long userId) {
        return jdbc.query(
                "SELECT fr.*, u1.username AS from_username, u1.display_name AS from_display_name, u1.avatar_key AS from_avatar_key, u2.username AS to_username, u2.display_name AS to_display_name, u2.avatar_key AS to_avatar_key FROM friend_requests fr JOIN users u1 ON fr.from_user_id = u1.id JOIN users u2 ON fr.to_user_id = u2.id WHERE (fr.from_user_id = ? OR fr.to_user_id = ?) AND fr.status = 'accepted' ORDER BY fr.updated_at DESC",
                rowMapperWithUsers, userId, userId);
    }

    @Override
    public void updateStatus(Long id, String status) {
        jdbc.update("UPDATE friend_requests SET status = ?, updated_at = datetime('now') WHERE id = ?", status, id);
    }

    @Override
    public void deleteFriendship(Long userId1, Long userId2) {
        jdbc.update("DELETE FROM friend_requests WHERE ((from_user_id = ? AND to_user_id = ?) OR (from_user_id = ? AND to_user_id = ?)) AND status = 'accepted'", userId1, userId2, userId2, userId1);
    }
}
