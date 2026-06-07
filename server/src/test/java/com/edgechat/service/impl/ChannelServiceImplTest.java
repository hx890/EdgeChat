package com.edgechat.service.impl;

import com.edgechat.ApiError;
import com.edgechat.domain.Channel;
import com.edgechat.domain.ChannelMember;
import com.edgechat.domain.User;
import com.edgechat.dto.request.CreateChannelRequest;
import com.edgechat.dto.request.InviteMembersRequest;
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
class ChannelServiceImplTest {

    @Mock private ChannelRepository channelRepository;
    @Mock private ChannelMemberRepository channelMemberRepository;
    @Mock private UserRepository userRepository;

    private ChannelServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ChannelServiceImpl(channelRepository, channelMemberRepository, userRepository);
    }

    @Test
    void createChannelRejectsBlankName() {
        CreateChannelRequest request = new CreateChannelRequest();
        request.setName(" ");

        ApiError error = assertThrows(ApiError.class,
                () -> service.createChannel(1L, true, "管理员", request));

        assertEquals("群组名称不能为空", error.getMessage());
    }

    @Test
    void createChannelRejectsPublicChannelForNonAdmin() {
        CreateChannelRequest request = new CreateChannelRequest();
        request.setName("general");
        request.setKind("public");

        ApiError error = assertThrows(ApiError.class,
                () -> service.createChannel(1L, false, "用户1", request));

        assertEquals("只有管理员才能创建公开群组", error.getMessage());
        assertEquals(403, error.getStatus());
    }

    @Test
    void createChannelSavesOwnerAndActiveMembers() {
        CreateChannelRequest request = new CreateChannelRequest();
        request.setName("private-room");
        request.setKind("private");
        request.setMemberUserIds(List.of(2L, 3L));
        Channel saved = channel(10L, "private-room", Channel.ChannelKind.private_channel, 1L);
        User owner = new User();
        owner.setId(1L);
        owner.setDisplayName("用户1");

        when(channelRepository.findAllPublicAndPrivate()).thenReturn(List.of());
        when(channelRepository.save(any(Channel.class))).thenReturn(saved);
        when(userRepository.isActiveById(2L)).thenReturn(true);
        when(userRepository.isActiveById(3L)).thenReturn(false);
        when(channelMemberRepository.findByChannelIdAndUserId(10L, 1L)).thenReturn(Optional.of(member(10L, 1L, ChannelMember.MemberRole.owner)));
        when(channelMemberRepository.countByChannelId(10L)).thenReturn(2);
        when(userRepository.findById(1L)).thenReturn(Optional.of(owner));

        var result = service.createChannel(1L, false, "用户1", request);

        assertEquals("private-room", result.getName());
        verify(channelMemberRepository).save(10L, 1L, "owner", null);
        verify(channelMemberRepository).save(10L, 2L, "member", 1L);
    }

    @Test
    void joinChannelRejectsPrivateChannel() {
        when(channelRepository.findById(10L)).thenReturn(Optional.of(channel(10L, "private", Channel.ChannelKind.private_channel, 1L)));

        ApiError error = assertThrows(ApiError.class, () -> service.joinChannel(2L, 10L));

        assertEquals("公开群组不存在", error.getMessage());
        assertEquals(404, error.getStatus());
    }

    @Test
    void updateMemberRoleRejectsOwnerRoleChange() {
        Channel channel = channel(10L, "room", Channel.ChannelKind.private_channel, 1L);
        when(channelRepository.findById(10L)).thenReturn(Optional.of(channel));
        when(channelMemberRepository.findByChannelIdAndUserId(10L, 2L)).thenReturn(Optional.of(member(10L, 2L, ChannelMember.MemberRole.owner)));

        ApiError error = assertThrows(ApiError.class,
                () -> service.updateMemberRole(1L, false, 10L, 2L, "admin"));

        assertEquals("不能修改群主角色", error.getMessage());
        assertEquals(403, error.getStatus());
    }

    private Channel channel(Long id, String name, Channel.ChannelKind kind, Long createdBy) {
        Channel channel = new Channel();
        channel.setId(id);
        channel.setName(name);
        channel.setDescription("");
        channel.setKind(kind);
        channel.setCreatedBy(createdBy);
        return channel;
    }

    private ChannelMember member(Long channelId, Long userId, ChannelMember.MemberRole role) {
        ChannelMember member = new ChannelMember();
        member.setChannelId(channelId);
        member.setUserId(userId);
        member.setRole(role);
        return member;
    }
}
