package com.edgechat.service.impl;

import com.edgechat.ApiError;
import com.edgechat.domain.Channel;
import com.edgechat.domain.ChannelMember;
import com.edgechat.dto.*;
import com.edgechat.dto.request.CreateChannelRequest;
import com.edgechat.dto.request.InviteMembersRequest;
import com.edgechat.dto.request.UpdateChannelRequest;
import com.edgechat.repository.ChannelMemberRepository;
import com.edgechat.repository.ChannelRepository;
import com.edgechat.repository.UserRepository;
import com.edgechat.service.ChannelService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ChannelServiceImpl implements ChannelService {

    private final ChannelRepository channelRepository;
    private final ChannelMemberRepository channelMemberRepository;
    private final UserRepository userRepository;

    @Override
    public ChannelsResponseDto listChannels(Long userId, boolean isAdmin) {
        var channels = channelRepository.findAccessibleChannels(userId);
        var allPublicChannels = channelRepository.findAllPublicAndPrivate().stream()
                .filter(ch -> ch.getKind() == Channel.ChannelKind.public_channel).toList();
        var privateChannels = new ArrayList<ChannelItemDto>();
        var publicChannels = new ArrayList<ChannelItemDto>();
        var joinedChannels = new ArrayList<ChannelItemDto>();

        for (var ch : channels) {
            if (ch.getKind() == Channel.ChannelKind.dm) continue;
            var item = toChannelItem(ch, userId, isAdmin);
            var membership = channelMemberRepository.findByChannelIdAndUserId(ch.getId(), userId);
            boolean isMember = membership.isPresent();

            if (ch.getKind() == Channel.ChannelKind.private_channel) {
                privateChannels.add(item);
                joinedChannels.add(item);
            } else if (isMember) {
                joinedChannels.add(item);
            }
        }

        for (var ch : allPublicChannels) {
            var item = toChannelItem(ch, userId, isAdmin);
            publicChannels.add(item);
        }

        var result = new ChannelsResponseDto();
        result.setChannels(joinedChannels);
        result.setPublicChannels(publicChannels);
        result.setPrivateChannels(privateChannels);
        return result;
    }

    @Override
    @Transactional
    public ChannelItemDto createChannel(Long userId, boolean isAdmin, String displayName, CreateChannelRequest request) {
        if (request.getName() == null || request.getName().trim().isEmpty()) {
            throw new ApiError("群组名称不能为空");
        }
        String kind = request.getKind() != null ? request.getKind() : "public";
        if (!kind.equals("public") && !kind.equals("private")) {
            throw new ApiError("群组类型无效");
        }
        if (kind.equals("public") && !isAdmin) {
            throw new ApiError("只有管理员才能创建公开群组", 403);
        }

        var existing = channelRepository.findAllPublicAndPrivate();
        for (var ch : existing) {
            if (ch.getName().equalsIgnoreCase(request.getName().trim())) {
                throw new ApiError("群组名称已存在");
            }
        }

        Channel channel = new Channel();
        channel.setName(request.getName().trim());
        channel.setDescription(request.getDescription() != null ? request.getDescription() : "");
        channel.setKind(Channel.ChannelKind.fromApiValue(kind));
        channel.setCreatedBy(userId);
        channel = channelRepository.save(channel);

        channelMemberRepository.save(channel.getId(), userId, "owner", null);

        List<Long> memberIds;
        if (request.getMemberUserIds() != null && !request.getMemberUserIds().isEmpty()) {
            memberIds = request.getMemberUserIds();
        } else if (request.getUserIds() != null && !request.getUserIds().isEmpty()) {
            memberIds = request.getUserIds();
        } else {
            memberIds = List.of();
        }
        for (Long memberId : memberIds) {
            if (!memberId.equals(userId) && userRepository.isActiveById(memberId)) {
                channelMemberRepository.save(channel.getId(), memberId, "member", userId);
            }
        }

        return toChannelItem(channel, userId, false);
    }

    @Override
    public void joinChannel(Long userId, Long channelId) {
        var channel = channelRepository.findById(channelId);
        if (channel.isEmpty() || channel.get().getDeletedAt() != null) {
            throw new ApiError("群组不存在", 404);
        }
        if (channel.get().getKind() != Channel.ChannelKind.public_channel) {
            throw new ApiError("公开群组不存在", 404);
        }
        channelMemberRepository.save(channelId, userId, "member", null);
    }

    @Override
    public ChannelMembersResponseDto getChannelMembers(Long userId, boolean isAdmin, Long channelId) {
        var channel = channelRepository.findById(channelId);
        if (channel.isEmpty() || channel.get().getDeletedAt() != null) {
            throw new ApiError("群组不存在", 404);
        }
        if (channel.get().getKind() == Channel.ChannelKind.dm) {
            throw new ApiError("无权查看群组成员", 403);
        }
        if (!isAdmin) {
            var membership = channelMemberRepository.findByChannelIdAndUserId(channelId, userId);
            if (membership.isEmpty()) {
                throw new ApiError("无权查看群组成员", 403);
            }
        }

        var members = channelMemberRepository.findByChannelId(channelId);
        var memberDtos = members.stream().map(this::toChannelMemberDto).toList();

        var roomInfo = new RoomInfoDto();
        roomInfo.setId(channel.get().getId());
        roomInfo.setName(channel.get().getName());
        roomInfo.setDescription(channel.get().getDescription());
        roomInfo.setAvatarKey(channel.get().getAvatarKey());
        roomInfo.setAvatarUrl(channel.get().getAvatarKey() != null ? "/files/" + encode(channel.get().getAvatarKey()) : "");
        roomInfo.setKind(channel.get().getKind().toApiValue());

        var myMembership = channelMemberRepository.findByChannelIdAndUserId(channelId, userId);
        roomInfo.setMyRole(myMembership.isPresent() ? myMembership.get().getRole().name() : "");
        roomInfo.setCanManage(isManager(userId, channel.get()));

        var result = new ChannelMembersResponseDto();
        result.setRoom(roomInfo);
        result.setMembers(memberDtos);
        return result;
    }

    @Override
    public ChannelItemDto updateChannel(Long userId, boolean isAdmin, Long channelId, UpdateChannelRequest request) {
        var channel = channelRepository.findById(channelId);
        if (channel.isEmpty() || channel.get().getDeletedAt() != null) {
            throw new ApiError("群组不存在", 404);
        }
        if (!isManager(userId, channel.get()) && !isAdmin) {
            throw new ApiError("只有群主或管理员可以编辑群组", 403);
        }
        if (request.getName() != null && request.getName().trim().isEmpty()) {
            throw new ApiError("群组名称不能为空");
        }

        var existing = channelRepository.findAllPublicAndPrivate();
        if (request.getName() != null) {
            for (var ch : existing) {
                if (!ch.getId().equals(channelId) && ch.getName().equalsIgnoreCase(request.getName().trim())) {
                    throw new ApiError("群组名称已存在");
                }
            }
        }

        var updated = channelRepository.findById(channelId).get();
        String newName = request.getName() != null ? request.getName().trim() : updated.getName();
        String newDescription = request.getDescription() != null ? request.getDescription() : updated.getDescription();
        String newAvatarKey = request.getAvatarKey() != null ? request.getAvatarKey() : updated.getAvatarKey();

        channelRepository.update(channelId, newName, newDescription, newAvatarKey);

        return toChannelItem(channelRepository.findById(channelId).get(), userId, isAdmin);
    }

    @Override
    @Transactional
    public List<ChannelMemberDto> inviteMembers(Long userId, boolean isAdmin, Long channelId, InviteMembersRequest request) {
        var channel = channelRepository.findById(channelId);
        if (channel.isEmpty() || channel.get().getDeletedAt() != null) {
            throw new ApiError("群组不存在", 404);
        }
        if (!isManager(userId, channel.get()) && !isAdmin) {
            throw new ApiError("只有群主或管理员可以邀请成员", 403);
        }

        List<Long> memberIds;
        if (request.getMemberUserIds() != null && !request.getMemberUserIds().isEmpty()) {
            memberIds = request.getMemberUserIds();
        } else if (request.getUserIds() != null && !request.getUserIds().isEmpty()) {
            memberIds = request.getUserIds();
        } else {
            memberIds = List.of();
        }
        if (memberIds.isEmpty()) {
            throw new ApiError("没有可邀请的用户");
        }

        for (Long memberId : memberIds) {
            if (userRepository.isActiveById(memberId)) {
                channelMemberRepository.save(channelId, memberId, "member", userId);
            }
        }

        var members = channelMemberRepository.findByChannelId(channelId);
        return members.stream().map(this::toChannelMemberDto).toList();
    }

    @Override
    @Transactional
    public List<ChannelMemberDto> removeMember(Long userId, boolean isAdmin, Long channelId, Long targetUserId) {
        var channel = channelRepository.findById(channelId);
        if (channel.isEmpty() || channel.get().getDeletedAt() != null) {
            throw new ApiError("群组不存在", 404);
        }
        if (!isManager(userId, channel.get()) && !isAdmin) {
            throw new ApiError("只有群主或管理员可以移除成员", 403);
        }

        var targetMembership = channelMemberRepository.findByChannelIdAndUserId(channelId, targetUserId);
        if (targetMembership.isEmpty()) {
            throw new ApiError("成员不存在", 404);
        }
        if (targetMembership.get().getRole() == ChannelMember.MemberRole.owner) {
            throw new ApiError("不能移除群主，请直接删除群组", 403);
        }

        channelMemberRepository.delete(channelId, targetUserId);
        var members = channelMemberRepository.findByChannelId(channelId);
        return members.stream().map(this::toChannelMemberDto).toList();
    }

    @Override
    public void deleteChannel(Long userId, boolean isAdmin, Long channelId) {
        var channel = channelRepository.findById(channelId);
        if (channel.isEmpty() || channel.get().getDeletedAt() != null) {
            throw new ApiError("群组不存在", 404);
        }
        if (!isManager(userId, channel.get()) && !isAdmin) {
            throw new ApiError("只有群主或管理员可以删除群组", 403);
        }
        channelRepository.softDelete(channelId);
    }

    @Override
    public void updateMemberRole(Long userId, boolean isAdmin, Long channelId, Long targetUserId, String role) {
        var channel = channelRepository.findById(channelId);
        if (channel.isEmpty() || channel.get().getDeletedAt() != null) {
            throw new ApiError("群组不存在", 404);
        }
        if (!isManager(userId, channel.get()) && !isAdmin) {
            throw new ApiError("只有群主可以设置管理员", 403);
        }
        if (!role.equals("admin") && !role.equals("member")) {
            throw new ApiError("角色无效，只能设置为 admin 或 member");
        }
        var targetMembership = channelMemberRepository.findByChannelIdAndUserId(channelId, targetUserId);
        if (targetMembership.isEmpty()) {
            throw new ApiError("该用户不是群组成员", 404);
        }
        if (targetMembership.get().getRole() == ChannelMember.MemberRole.owner) {
            throw new ApiError("不能修改群主角色", 403);
        }
        channelMemberRepository.updateRole(channelId, targetUserId, role);
    }

    private boolean isManager(Long userId, Channel channel) {
        if (channel.getCreatedBy() != null && channel.getCreatedBy().equals(userId)) {
            return true;
        }
        var membership = channelMemberRepository.findByChannelIdAndUserId(channel.getId(), userId);
        return membership.isPresent() && (membership.get().getRole() == ChannelMember.MemberRole.owner || membership.get().getRole() == ChannelMember.MemberRole.admin);
    }

    private ChannelItemDto toChannelItem(Channel ch, Long userId, boolean isAdmin) {
        var item = new ChannelItemDto();
        item.setId(ch.getId());
        item.setName(ch.getName());
        item.setDescription(ch.getDescription());
        item.setAvatarKey(ch.getAvatarKey());
        item.setAvatarUrl(ch.getAvatarKey() != null ? "/files/" + encode(ch.getAvatarKey()) : "");
        item.setKind(ch.getKind().toApiValue());

        var membership = channelMemberRepository.findByChannelIdAndUserId(ch.getId(), userId);
        item.setIsMember(membership.isPresent());
        item.setMyRole(membership.isPresent() ? membership.get().getRole().name() : "");

        boolean canManage = isManager(userId, ch) || isAdmin;
        item.setCanManage(canManage);

        if (ch.getCreatedBy() != null) {
            var owner = userRepository.findById(ch.getCreatedBy());
            item.setOwnerDisplayName(owner.isPresent() ? owner.get().getDisplayName() : "");
        } else {
            item.setOwnerDisplayName("");
        }

        item.setMemberCount(channelMemberRepository.countByChannelId(ch.getId()));
        return item;
    }

    private ChannelMemberDto toChannelMemberDto(ChannelMember cm) {
        var dto = new ChannelMemberDto();
        dto.setId(cm.getUserId());
        dto.setUsername(cm.getUsername() != null ? cm.getUsername() : "");
        dto.setDisplayName(cm.getDisplayName() != null ? cm.getDisplayName() : "");
        dto.setAvatarUrl(cm.getAvatarKey() != null ? "/files/" + encode(cm.getAvatarKey()) : "");
        dto.setRole(cm.getRole().name());
        dto.setJoinedAt(cm.getJoinedAt());
        return dto;
    }

    private String encode(String key) {
        return URLEncoder.encode(key, StandardCharsets.UTF_8);
    }
}
