package com.edgechat.service;

import com.edgechat.dto.BootstrapDto;
import com.edgechat.dto.SessionDto;
import com.edgechat.dto.SiteSettingsDto;
import com.edgechat.dto.UserBriefDto;
import com.edgechat.dto.request.RegisterRequest;
import com.edgechat.dto.request.UpdateProfileRequest;
import java.util.List;

public interface UserService {
    SiteSettingsDto getSiteSettings();
    List<UserBriefDto> getActiveUsers(Long excludeUserId);
    BootstrapDto getBootstrap(Long userId, boolean isAdmin);
    SessionDto updateProfile(Long userId, UpdateProfileRequest request);
    void registerWithInvite(String token, RegisterRequest request);
    Object getRegisterInviteInfo(String token);
}
