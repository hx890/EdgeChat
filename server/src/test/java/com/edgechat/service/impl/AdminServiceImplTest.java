package com.edgechat.service.impl;

import com.edgechat.ApiError;
import com.edgechat.domain.Channel;
import com.edgechat.domain.User;
import com.edgechat.dto.request.CreateAdminUserRequest;
import com.edgechat.dto.request.ResetPasswordRequest;
import com.edgechat.dto.request.UpdateSiteSettingsRequest;
import com.edgechat.repository.ChannelMemberRepository;
import com.edgechat.repository.ChannelRepository;
import com.edgechat.repository.MessageRepository;
import com.edgechat.repository.RegistrationInviteRepository;
import com.edgechat.repository.SiteSettingRepository;
import com.edgechat.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminServiceImplTest {

    @Mock private UserRepository userRepository;
    @Mock private ChannelRepository channelRepository;
    @Mock private ChannelMemberRepository channelMemberRepository;
    @Mock private MessageRepository messageRepository;
    @Mock private RegistrationInviteRepository registrationInviteRepository;
    @Mock private SiteSettingRepository siteSettingRepository;
    @Mock private JdbcTemplate jdbc;

    private AdminServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AdminServiceImpl(
                userRepository,
                channelRepository,
                channelMemberRepository,
                messageRepository,
                registrationInviteRepository,
                siteSettingRepository,
                jdbc);
    }

    @Test
    void getSiteSettingsUsesDefaultsWhenRepositoryEmpty() {
        when(siteSettingRepository.findAll()).thenReturn(List.of());

        var result = service.getSiteSettings();

        assertEquals("Edgechat", result.getSiteName());
        assertEquals("", result.getSiteIconUrl());
    }

    @Test
    void updateSiteSettingsRejectsBlankSiteName() {
        var request = new UpdateSiteSettingsRequest();
        request.setSiteName("   ");

        ApiError error = assertThrows(ApiError.class, () -> service.updateSiteSettings(request));

        assertEquals("站点名称不能为空", error.getMessage());
    }

    @Test
    void createUserSavesHashedUser() {
        var request = new CreateAdminUserRequest();
        request.setUsername(" user1 ");
        request.setPassword("password123");
        request.setDisplayName(" 用户1 ");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(10L);
            user.setCreatedAt(LocalDateTime.now());
            return user;
        });

        var result = service.createUser(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();
        assertEquals("user1", saved.getUsername());
        assertEquals("用户1", saved.getDisplayName());
        assertFalse(saved.getIsDisabled());
        assertFalse(saved.getIsAdmin());
        assertTrue(saved.getPasswordHash() != null && !saved.getPasswordHash().isBlank());
        assertTrue(saved.getPasswordSalt() != null && !saved.getPasswordSalt().isBlank());
        assertEquals("user1", result.getUsername());
    }

    @Test
    void resetPasswordRejectsBlankPassword() {
        var request = new ResetPasswordRequest();
        request.setPassword(" ");

        ApiError error = assertThrows(ApiError.class, () -> service.resetPassword(1L, request));

        assertEquals("密码不能为空", error.getMessage());
    }

    @Test
    void listChannelsMapsOwnerAndCounts() {
        Channel channel = new Channel();
        channel.setId(5L);
        channel.setName("general");
        channel.setDescription("public room");
        channel.setKind(Channel.ChannelKind.public_channel);
        channel.setCreatedBy(1L);
        channel.setCreatedAt(LocalDateTime.now());
        User owner = new User();
        owner.setId(1L);
        owner.setDisplayName("管理员");

        when(channelRepository.findAllPublicAndPrivate()).thenReturn(List.of(channel));
        when(userRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(channelMemberRepository.countByChannelId(5L)).thenReturn(3);
        when(messageRepository.countByChannelId(5L)).thenReturn(7L);

        var result = service.listChannels();

        assertEquals(1, result.size());
        assertEquals("general", result.get(0).getName());
        assertEquals("public", result.get(0).getKind());
        assertEquals("管理员", result.get(0).getOwnerDisplayName());
        assertEquals(3, result.get(0).getMemberCount());
        assertEquals(7, result.get(0).getMessageCount());
        verify(channelMemberRepository).countByChannelId(anyLong());
    }

    @Test
    void deleteChannelSoftDeletesChannel() {
        service.deleteChannel(9L);

        verify(channelRepository).softDelete(9L);
    }
}
