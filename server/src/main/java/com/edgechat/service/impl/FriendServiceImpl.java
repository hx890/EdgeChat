package com.edgechat.service.impl;

import com.edgechat.ApiError;
import com.edgechat.domain.Channel;
import com.edgechat.domain.FriendRequest;
import com.edgechat.domain.Message;
import com.edgechat.dto.FriendRequestDto;
import com.edgechat.dto.UserBriefDto;
import com.edgechat.repository.ChannelMemberRepository;
import com.edgechat.repository.ChannelRepository;
import com.edgechat.repository.FriendRequestRepository;
import com.edgechat.repository.MessageRepository;
import com.edgechat.repository.UserRepository;
import com.edgechat.service.FriendService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
@RequiredArgsConstructor
public class FriendServiceImpl implements FriendService {

    private final FriendRequestRepository friendRequestRepository;
    private final UserRepository userRepository;
    private final ChannelRepository channelRepository;
    private final ChannelMemberRepository channelMemberRepository;
    private final MessageRepository messageRepository;

    @Override
    public FriendRequestDto sendRequest(Long fromUserId, String toUsername, String message) {
        var toUser = userRepository.findByUsername(toUsername);
        if (toUser.isEmpty() || toUser.get().getDeletedAt() != null) {
            throw new ApiError("用户不存在", 404);
        }

        Long toUserId = toUser.get().getId();
        if (toUserId.equals(fromUserId)) {
            throw new ApiError("不能添加自己为好友");
        }

        if (friendRequestRepository.areFriends(fromUserId, toUserId)) {
            throw new ApiError("已经是好友了");
        }

        var existingPending = friendRequestRepository.findPendingBetween(fromUserId, toUserId);
        if (existingPending.isPresent()) {
            throw new ApiError("已发送过好友请求，等待对方验证");
        }

        var reversePending = friendRequestRepository.findPendingBetween(toUserId, fromUserId);
        if (reversePending.isPresent()) {
            throw new ApiError("对方已向你发送好友请求，请先处理");
        }

        FriendRequest fr = new FriendRequest();
        fr.setFromUserId(fromUserId);
        fr.setToUserId(toUserId);
        fr.setStatus("pending");
        fr.setMessage(message != null ? message : "");
        friendRequestRepository.save(fr);

        return friendRequestRepository.findById(fr.getId()).map(this::toDtoWithUsers).orElse(toDto(fr));
    }

    @Override
    @Transactional
    public FriendRequestDto acceptRequest(Long requestId, Long userId) {
        var fr = friendRequestRepository.findById(requestId);
        if (fr.isEmpty()) {
            throw new ApiError("请求不存在", 404);
        }

        FriendRequest request = fr.get();
        if (!request.getToUserId().equals(userId)) {
            throw new ApiError("无权操作此请求", 403);
        }
        if (!"pending".equals(request.getStatus())) {
            throw new ApiError("请求已处理");
        }

        friendRequestRepository.updateStatus(requestId, "accepted");

        Long smaller = Math.min(request.getFromUserId(), request.getToUserId());
        Long larger = Math.max(request.getFromUserId(), request.getToUserId());
        String dmKey = smaller + ":" + larger;

        var existingDm = channelRepository.findDmByDmKey(dmKey);
        Long dmChannelId;
        if (existingDm.isPresent()) {
            dmChannelId = existingDm.get().getId();
        } else {
            Channel dm = new Channel();
            dm.setName(dmKey);
            dm.setKind(Channel.ChannelKind.dm);
            dm.setDmKey(dmKey);
            dm.setDescription("");
            dm = channelRepository.save(dm);
            dmChannelId = dm.getId();
            channelMemberRepository.save(dmChannelId, smaller, "member", null);
            channelMemberRepository.save(dmChannelId, larger, "member", null);
        }

        Message systemMsg = new Message();
        systemMsg.setChannelId(dmChannelId);
        systemMsg.setSenderId(null);
        systemMsg.setContent("我们已经是好友了，开始聊天吧！");
        messageRepository.save(systemMsg);

        request.setStatus("accepted");
        return friendRequestRepository.findById(requestId).map(this::toDtoWithUsers).orElse(toDto(request));
    }

    @Override
    public FriendRequestDto rejectRequest(Long requestId, Long userId) {
        var fr = friendRequestRepository.findById(requestId);
        if (fr.isEmpty()) {
            throw new ApiError("请求不存在", 404);
        }

        FriendRequest request = fr.get();
        if (!request.getToUserId().equals(userId)) {
            throw new ApiError("无权操作此请求", 403);
        }
        if (!"pending".equals(request.getStatus())) {
            throw new ApiError("请求已处理");
        }

        friendRequestRepository.updateStatus(requestId, "rejected");
        request.setStatus("rejected");
        return friendRequestRepository.findById(requestId).map(this::toDtoWithUsers).orElse(toDto(request));
    }

    @Override
    public List<FriendRequestDto> listIncoming(Long userId) {
        return friendRequestRepository.findIncoming(userId).stream().map(this::toDtoWithUsers).toList();
    }

    @Override
    public List<FriendRequestDto> listOutgoing(Long userId) {
        return friendRequestRepository.findOutgoing(userId).stream().map(this::toDtoWithUsers).toList();
    }

    @Override
    public List<FriendRequestDto> listFriends(Long userId) {
        return friendRequestRepository.findFriends(userId).stream().map(this::toDtoWithUsers).toList();
    }

    @Override
    public boolean areFriends(Long userId1, Long userId2) {
        return friendRequestRepository.areFriends(userId1, userId2);
    }

    @Override
    public void deleteFriend(Long userId, Long friendUserId) {
        if (!friendRequestRepository.areFriends(userId, friendUserId)) {
            throw new ApiError("不是好友关系", 404);
        }
        friendRequestRepository.deleteFriendship(userId, friendUserId);
    }

    private FriendRequestDto toDto(FriendRequest fr) {
        var dto = new FriendRequestDto();
        dto.setId(fr.getId());
        dto.setStatus(fr.getStatus());
        dto.setMessage(fr.getMessage());
        dto.setCreatedAt(fr.getCreatedAt());
        return dto;
    }

    private FriendRequestDto toDtoWithUsers(FriendRequest fr) {
        var dto = new FriendRequestDto();
        dto.setId(fr.getId());
        dto.setStatus(fr.getStatus());
        dto.setMessage(fr.getMessage());
        dto.setCreatedAt(fr.getCreatedAt());

        var from = new UserBriefDto();
        from.setId(fr.getFromUserId());
        from.setUsername(fr.getFromUsername());
        from.setDisplayName(fr.getFromDisplayName());
        from.setAvatarUrl(fr.getFromAvatarKey() != null ? "/files/" + encode(fr.getFromAvatarKey()) : "");
        dto.setFromUser(from);

        var to = new UserBriefDto();
        to.setId(fr.getToUserId());
        to.setUsername(fr.getToUsername());
        to.setDisplayName(fr.getToDisplayName());
        to.setAvatarUrl(fr.getToAvatarKey() != null ? "/files/" + encode(fr.getToAvatarKey()) : "");
        dto.setToUser(to);

        return dto;
    }

    private String encode(String key) {
        return URLEncoder.encode(key, StandardCharsets.UTF_8);
    }
}
