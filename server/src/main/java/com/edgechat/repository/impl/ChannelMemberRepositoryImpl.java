package com.edgechat.repository.impl;

import com.edgechat.domain.ChannelMember;
import com.edgechat.repository.ChannelMemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class ChannelMemberRepositoryImpl implements ChannelMemberRepository {

    private final JdbcTemplate jdbc;

    private final RowMapper<ChannelMember> rowMapper = (rs, rowNum) -> {
        ChannelMember cm = new ChannelMember();
        cm.setChannelId(rs.getLong("channel_id"));
        cm.setUserId(rs.getLong("user_id"));
        cm.setRole(ChannelMember.MemberRole.valueOf(rs.getString("role")));
        var invitedBy = rs.getObject("invited_by");
        cm.setInvitedBy(invitedBy != null ? ((Number) invitedBy).longValue() : null);
        cm.setJoinedAt(TimestampHelper.getLocalDateTime(rs, "joined_at"));
        return cm;
    };

    private final RowMapper<ChannelMember> memberWithUserRowMapper = (rs, rowNum) -> {
        ChannelMember cm = rowMapper.mapRow(rs, rowNum);
        cm.setUsername(rs.getString("username"));
        cm.setDisplayName(rs.getString("display_name"));
        cm.setAvatarKey(rs.getString("avatar_key"));
        return cm;
    };

    @Override
    public Optional<ChannelMember> findByChannelIdAndUserId(Long channelId, Long userId) {
        var results = jdbc.query("SELECT * FROM channel_members WHERE channel_id = ? AND user_id = ?", rowMapper, channelId, userId);
        return results.stream().findFirst();
    }

    @Override
    public List<ChannelMember> findByChannelId(Long channelId) {
        return jdbc.query(
                "SELECT cm.*, u.username, u.display_name, u.avatar_key FROM channel_members cm JOIN users u ON cm.user_id = u.id WHERE cm.channel_id = ? ORDER BY CASE WHEN cm.role = 'owner' THEN 0 ELSE 1 END, u.display_name ASC",
                memberWithUserRowMapper, channelId);
    }

    @Override
    public void save(Long channelId, Long userId, String role, Long invitedBy) {
        jdbc.update("INSERT OR IGNORE INTO channel_members (channel_id, user_id, role, invited_by) VALUES (?, ?, ?, ?)",
                channelId, userId, role, invitedBy);
    }

    @Override
    public void delete(Long channelId, Long userId) {
        jdbc.update("DELETE FROM channel_members WHERE channel_id = ? AND user_id = ?", channelId, userId);
    }

    @Override
    public int countByChannelId(Long channelId) {
        var count = jdbc.queryForObject("SELECT COUNT(*) FROM channel_members WHERE channel_id = ?", Integer.class, channelId);
        return count != null ? count : 0;
    }

    @Override
    public void updateRole(Long channelId, Long userId, String role) {
        jdbc.update("UPDATE channel_members SET role = ? WHERE channel_id = ? AND user_id = ?", role, channelId, userId);
    }
}
