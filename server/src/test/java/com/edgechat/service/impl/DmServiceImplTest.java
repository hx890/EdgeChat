package com.edgechat.service.impl;

import com.edgechat.ApiError;
import com.edgechat.domain.Channel;
import com.edgechat.domain.ChannelMember;
import com.edgechat.domain.User;
import com.edgechat.dto.request.OpenDmRequest;
import com.edgechat.repository.ChannelMemberRepository;
import com.edgechat.repository.ChannelRepository;
import com.edgechat.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DmServiceImplTest {

    @Mock private ChannelRepository channelRepository;
    @Mock private ChannelMemberRepository channelMemberRepository;
    @Mock private UserRepository userRepository;

    private DmServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new DmServiceImpl(channelRepository, channelMemberRepository, userRepository);
    }

    @Test
    void openDmRejectsMissingTargetUserId() {
        ApiError error = assertThrows(ApiError.class, () -> service.openDm(1L, new OpenDmRequest()));

        assertEquals("请选择有效用户", error.getMessage());
    }

    @Test
    void openDmReturnsExistingDm() {
        OpenDmRequest request = new OpenDmRequest();
        request.setUserId(2L);
        User target = user(2L, "user2", "用户2");
        Channel dm = dmChannel(20L, "1:2");

        when(userRepository.findById(2L)).thenReturn(Optional.of(target));
        when(channelRepository.findDmByDmKey("1:2")).thenReturn(Optional.of(dm));
        when(channelMemberRepository.findByChannelId(20L)).thenReturn(List.of(member(20L, 1L), member(20L, 2L)));

        var result = service.openDm(1L, request);

        assertEquals(20L, result.getId());
        assertEquals("1:2", result.getName());
        assertEquals(2L, result.getOtherUser().getId());
    }

    @Test
    void openDmCreatesDmWhenMissing() {
        OpenDmRequest request = new OpenDmRequest();
        request.setUserId(2L);
        User target = user(2L, "user2", "用户2");
        Channel saved = dmChannel(20L, "1:2");

        when(userRepository.findById(2L)).thenReturn(Optional.of(target));
        when(channelRepository.findDmByDmKey("1:2")).thenReturn(Optional.empty());
        when(channelRepository.save(any(Channel.class))).thenReturn(saved);
        when(channelMemberRepository.findByChannelId(20L)).thenReturn(List.of(member(20L, 1L), member(20L, 2L)));

        var result = service.openDm(1L, request);

        assertEquals(20L, result.getId());
        verify(channelMemberRepository).save(20L, 1L, "member", null);
        verify(channelMemberRepository).save(20L, 2L, "member", null);
    }

    private User user(Long id, String username, String displayName) {
        User user = new User();
        user.setId(id);
        user.setUsername(username);
        user.setDisplayName(displayName);
        user.setIsDisabled(false);
        return user;
    }

    private Channel dmChannel(Long id, String dmKey) {
        Channel channel = new Channel();
        channel.setId(id);
        channel.setName(dmKey);
        channel.setDmKey(dmKey);
        channel.setKind(Channel.ChannelKind.dm);
        channel.setDescription("");
        return channel;
    }

    private ChannelMember member(Long channelId, Long userId) {
        ChannelMember member = new ChannelMember();
        member.setChannelId(channelId);
        member.setUserId(userId);
        member.setRole(ChannelMember.MemberRole.member);
        return member;
    }
}
