package com.edgechat.service.impl;

import com.edgechat.ApiError;
import com.edgechat.domain.User;
import com.edgechat.dto.*;
import com.edgechat.dto.request.RegisterRequest;
import com.edgechat.dto.request.UpdateProfileRequest;
import com.edgechat.infra.SessionStore;
import com.edgechat.repository.SiteSettingRepository;
import com.edgechat.repository.UserRepository;
import com.edgechat.service.ChannelService;
import com.edgechat.service.DmService;
import com.edgechat.service.FriendService;
import com.edgechat.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private static final Duration SESSION_TTL = Duration.ofDays(7);

    private final SiteSettingRepository siteSettingRepository;
    private final UserRepository userRepository;
    private final ChannelService channelService;
    private final DmService dmService;
    private final FriendService friendService;
    private final SessionStore sessionStore;

    @Override
    public SiteSettingsDto getSiteSettings() {
        var settings = siteSettingRepository.findAll();
        var map = settings.stream()
                .collect(java.util.stream.Collectors.toMap(
                        s -> s.getSettingKey(),
                        s -> s.getSettingValue()));
        SiteSettingsDto dto = new SiteSettingsDto();
        dto.setSiteName(map.getOrDefault("site_name", "Edgechat"));
        dto.setSiteIconUrl(map.getOrDefault("site_icon_url", ""));
        return dto;
    }

    @Override
    public List<UserBriefDto> getActiveUsers(Long excludeUserId) {
        var users = userRepository.findActiveUsersExclude(excludeUserId);
        return users.stream().map(this::toUserBrief).toList();
    }

    @Override
    public BootstrapDto getBootstrap(Long userId, boolean isAdmin) {
        BootstrapDto dto = new BootstrapDto();
        dto.setUsers(getActiveUsers(userId));
        dto.setChannels(channelService.listChannels(userId, isAdmin).getChannels());
        dto.setPublicChannels(channelService.listChannels(userId, isAdmin).getPublicChannels());
        dto.setDms(dmService.listDms(userId));
        dto.setFriends(friendService.listFriends(userId));
        dto.setFriendRequests(friendService.listIncoming(userId));
        return dto;
    }

    @Override
    public SessionDto updateProfile(Long userId, UpdateProfileRequest request) {
        if (request.getDisplayName() != null && request.getDisplayName().trim().isEmpty()) {
            throw new ApiError("显示名称不能为空");
        }

        String displayName = request.getDisplayName() != null ? request.getDisplayName().trim() : null;
        String avatarKey = request.getAvatarKey();
        userRepository.updateProfile(userId, displayName, avatarKey);

        var user = userRepository.findById(userId);
        if (user.isEmpty()) {
            throw new ApiError("用户不存在", 404);
        }

        SessionDto session = new SessionDto();
        session.setUserId(userId);
        session.setUsername(user.get().getUsername());
        session.setDisplayName(user.get().getDisplayName());
        session.setAvatarUrl(user.get().getAvatarKey() != null ? "/files/" + encode(user.get().getAvatarKey()) : "");
        session.setIsAdmin(user.get().getIsAdmin());
        session.setSessionVersion(user.get().getSessionVersion());
        return session;
    }

    @Override
    public void registerWithInvite(String token, RegisterRequest request) {
        throw new UnsupportedOperationException("Handled in PublicController");
    }

    @Override
    public Object getRegisterInviteInfo(String token) {
        throw new UnsupportedOperationException("Handled in PublicController");
    }

    private UserBriefDto toUserBrief(User user) {
        var dto = new UserBriefDto();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setDisplayName(user.getDisplayName());
        dto.setAvatarUrl(user.getAvatarKey() != null ? "/files/" + encode(user.getAvatarKey()) : "");
        return dto;
    }

    private String encode(String key) {
        return URLEncoder.encode(key, StandardCharsets.UTF_8);
    }
}
