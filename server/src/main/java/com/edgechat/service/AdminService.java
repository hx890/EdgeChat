package com.edgechat.service;

import com.edgechat.dto.AdminOverviewDto;
import com.edgechat.dto.AdminChannelItemDto;
import com.edgechat.dto.AdminDmItemDto;
import com.edgechat.dto.AdminMessageSearchItemDto;
import com.edgechat.dto.AdminUserItemDto;
import com.edgechat.dto.InviteItemDto;
import com.edgechat.dto.SiteSettingsDto;
import com.edgechat.dto.request.CreateAdminUserRequest;
import com.edgechat.dto.request.CreateInviteRequest;
import com.edgechat.dto.request.ResetPasswordRequest;
import com.edgechat.dto.request.UpdateAdminUserRequest;
import com.edgechat.dto.request.UpdateSiteSettingsRequest;
import java.util.List;

public interface AdminService {
    AdminOverviewDto getOverview();
    SiteSettingsDto getSiteSettings();
    SiteSettingsDto updateSiteSettings(UpdateSiteSettingsRequest request);
    List<InviteItemDto> listRegisterLinks();
    InviteItemDto createRegisterLink(Long adminUserId, String adminDisplayName, CreateInviteRequest request);
    void revokeRegisterLink(Long inviteId);
    List<AdminUserItemDto> listUsers();
    AdminUserItemDto createUser(CreateAdminUserRequest request);
    void updateUser(Long userId, UpdateAdminUserRequest request);
    void resetPassword(Long userId, ResetPasswordRequest request);
    void deleteUser(Long userId);
    List<AdminChannelItemDto> listChannels();
    void deleteChannel(Long channelId);
    List<AdminDmItemDto> listDms();
    List<AdminMessageSearchItemDto> searchMessages(String keyword, Long channelId, Long userId, String kind, int limit);
}
