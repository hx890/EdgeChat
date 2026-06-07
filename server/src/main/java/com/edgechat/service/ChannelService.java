package com.edgechat.service;

import com.edgechat.dto.*;
import com.edgechat.dto.request.CreateChannelRequest;
import com.edgechat.dto.request.InviteMembersRequest;
import com.edgechat.dto.request.UpdateChannelRequest;
import java.util.List;

public interface ChannelService {
    ChannelsResponseDto listChannels(Long userId, boolean isAdmin);
    ChannelItemDto createChannel(Long userId, boolean isAdmin, String displayName, CreateChannelRequest request);
    void joinChannel(Long userId, Long channelId);
    ChannelMembersResponseDto getChannelMembers(Long userId, boolean isAdmin, Long channelId);
    ChannelItemDto updateChannel(Long userId, boolean isAdmin, Long channelId, UpdateChannelRequest request);
    List<ChannelMemberDto> inviteMembers(Long userId, boolean isAdmin, Long channelId, InviteMembersRequest request);
    List<ChannelMemberDto> removeMember(Long userId, boolean isAdmin, Long channelId, Long targetUserId);
    void updateMemberRole(Long userId, boolean isAdmin, Long channelId, Long targetUserId, String role);
    void deleteChannel(Long userId, boolean isAdmin, Long channelId);
}
