package com.edgechat.service.impl;

import com.edgechat.ApiError;
import com.edgechat.domain.Channel;
import com.edgechat.dto.DmItemDto;
import com.edgechat.dto.UserBriefDto;
import com.edgechat.dto.request.OpenDmRequest;
import com.edgechat.repository.ChannelMemberRepository;
import com.edgechat.repository.ChannelRepository;
import com.edgechat.repository.UserRepository;
import com.edgechat.service.DmService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DmServiceImpl implements DmService {

    private final ChannelRepository channelRepository;
    private final ChannelMemberRepository channelMemberRepository;
    private final UserRepository userRepository;

    @Override
    public List<DmItemDto> listDms(Long userId) {
        var dmChannels = channelRepository.findDmsByUserId(userId);
        return dmChannels.stream().map(ch -> toDmItem(ch, userId)).toList();
    }

    @Override
    @Transactional
    public DmItemDto openDm(Long userId, OpenDmRequest request) {
        if (request.getUserId() == null) {
            throw new ApiError("请选择有效用户");
        }
        var targetUser = userRepository.findById(request.getUserId());
        if (targetUser.isEmpty() || targetUser.get().getDeletedAt() != null || Boolean.TRUE.equals(targetUser.get().getIsDisabled())) {
            throw new ApiError("目标用户不存在", 404);
        }

        long smaller = Math.min(userId, request.getUserId());
        long larger = Math.max(userId, request.getUserId());
        String dmKey = smaller + ":" + larger;

        var existing = channelRepository.findDmByDmKey(dmKey);
        if (existing.isPresent()) {
            return toDmItem(existing.get(), userId);
        }

        Channel dm = new Channel();
        dm.setName(dmKey);
        dm.setKind(Channel.ChannelKind.dm);
        dm.setDmKey(dmKey);
        dm.setDescription("");
        dm = channelRepository.save(dm);

        channelMemberRepository.save(dm.getId(), smaller, "member", null);
        channelMemberRepository.save(dm.getId(), larger, "member", null);

        return toDmItem(dm, userId);
    }

    private DmItemDto toDmItem(Channel ch, Long currentUserId) {
        var item = new DmItemDto();
        item.setId(ch.getId());
        item.setKind("dm");
        item.setName(ch.getDmKey() != null ? ch.getDmKey() : ch.getName());

        var members = channelMemberRepository.findByChannelId(ch.getId());
        var otherMember = members.stream()
                .filter(m -> !m.getUserId().equals(currentUserId))
                .findFirst();

        if (otherMember.isPresent()) {
            var otherUser = userRepository.findById(otherMember.get().getUserId());
            var brief = new UserBriefDto();
            if (otherUser.isPresent()) {
                brief.setId(otherUser.get().getId());
                brief.setUsername(otherUser.get().getUsername());
                brief.setDisplayName(otherUser.get().getDisplayName());
                brief.setAvatarUrl(otherUser.get().getAvatarKey() != null ? "/files/" + encode(otherUser.get().getAvatarKey()) : "");
            } else {
                brief.setId(otherMember.get().getUserId());
                brief.setUsername("");
                brief.setDisplayName("");
                brief.setAvatarUrl("");
            }
            item.setOtherUser(brief);
        }

        return item;
    }

    private String encode(String key) {
        return URLEncoder.encode(key, StandardCharsets.UTF_8);
    }
}
