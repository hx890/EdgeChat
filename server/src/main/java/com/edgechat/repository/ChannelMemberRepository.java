package com.edgechat.repository;

import com.edgechat.domain.ChannelMember;
import java.util.List;
import java.util.Optional;

public interface ChannelMemberRepository {
    Optional<ChannelMember> findByChannelIdAndUserId(Long channelId, Long userId);
    List<ChannelMember> findByChannelId(Long channelId);
    void save(Long channelId, Long userId, String role, Long invitedBy);
    void delete(Long channelId, Long userId);
    int countByChannelId(Long channelId);
    void updateRole(Long channelId, Long userId, String role);
}
