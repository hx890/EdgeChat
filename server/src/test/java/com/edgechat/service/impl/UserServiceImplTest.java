package com.edgechat.service.impl;

import com.edgechat.ApiError;
import com.edgechat.domain.SiteSetting;
import com.edgechat.domain.User;
import com.edgechat.dto.ChannelsResponseDto;
import com.edgechat.dto.request.UpdateProfileRequest;
import com.edgechat.infra.SessionStore;
import com.edgechat.repository.SiteSettingRepository;
import com.edgechat.repository.UserRepository;
import com.edgechat.service.ChannelService;
import com.edgechat.service.DmService;
import com.edgechat.service.FriendService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock private SiteSettingRepository siteSettingRepository;
    @Mock private UserRepository userRepository;
    @Mock private ChannelService channelService;
    @Mock private DmService dmService;
    @Mock private FriendService friendService;
    @Mock private SessionStore sessionStore;

    private UserServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new UserServiceImpl(
                siteSettingRepository,
                userRepository,
                channelService,
                dmService,
                friendService,
                sessionStore);
    }

    @Test
    void getSiteSettingsMapsConfiguredValues() {
        when(siteSettingRepository.findAll()).thenReturn(List.of(setting("site_name", "My Chat"), setting("site_icon_url", "/icon.png")));

        var result = service.getSiteSettings();

        assertEquals("My Chat", result.getSiteName());
        assertEquals("/icon.png", result.getSiteIconUrl());
    }

    @Test
    void updateProfileRejectsBlankDisplayName() {
        UpdateProfileRequest request = new UpdateProfileRequest();
        request.setDisplayName(" ");

        ApiError error = assertThrows(ApiError.class, () -> service.updateProfile(1L, request));

        assertEquals("显示名称不能为空", error.getMessage());
    }

    @Test
    void updateProfileUpdatesRepositoryAndReturnsSession() {
        UpdateProfileRequest request = new UpdateProfileRequest();
        request.setDisplayName(" 新名字 ");
        request.setAvatarKey("avatar.png");
        User user = new User();
        user.setId(1L);
        user.setUsername("user1");
        user.setDisplayName("新名字");
        user.setAvatarKey("avatar.png");
        user.setIsAdmin(false);
        user.setSessionVersion(0);

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        var result = service.updateProfile(1L, request);

        verify(userRepository).updateProfile(1L, "新名字", "avatar.png");
        assertEquals("user1", result.getUsername());
        assertEquals("新名字", result.getDisplayName());
        assertEquals("/files/avatar.png", result.getAvatarUrl());
    }

    @Test
    void getBootstrapComposesUserChannelsDmsAndFriends() {
        ChannelsResponseDto channels = new ChannelsResponseDto();
        channels.setChannels(List.of());
        channels.setPublicChannels(List.of());

        when(userRepository.findActiveUsersExclude(1L)).thenReturn(List.of());
        when(channelService.listChannels(1L, false)).thenReturn(channels);
        when(dmService.listDms(1L)).thenReturn(List.of());
        when(friendService.listFriends(1L)).thenReturn(List.of());
        when(friendService.listIncoming(1L)).thenReturn(List.of());

        var result = service.getBootstrap(1L, false);

        assertEquals(0, result.getUsers().size());
        assertEquals(0, result.getChannels().size());
        assertEquals(0, result.getDms().size());
    }

    private SiteSetting setting(String key, String value) {
        SiteSetting setting = new SiteSetting();
        setting.setSettingKey(key);
        setting.setSettingValue(value);
        return setting;
    }
}
