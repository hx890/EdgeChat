package com.edgechat.service.impl;

import com.edgechat.ApiError;
import com.edgechat.domain.RegistrationInvite;
import com.edgechat.domain.User;
import com.edgechat.dto.*;
import com.edgechat.dto.request.CreateAdminUserRequest;
import com.edgechat.dto.request.CreateInviteRequest;
import com.edgechat.dto.request.ResetPasswordRequest;
import com.edgechat.dto.request.UpdateAdminUserRequest;
import com.edgechat.dto.request.UpdateSiteSettingsRequest;
import com.edgechat.repository.ChannelMemberRepository;
import com.edgechat.repository.ChannelRepository;
import com.edgechat.repository.MessageRepository;
import com.edgechat.repository.RegistrationInviteRepository;
import com.edgechat.repository.SiteSettingRepository;
import com.edgechat.repository.UserRepository;
import com.edgechat.security.PasswordUtil;
import com.edgechat.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

    private final UserRepository userRepository;
    private final ChannelRepository channelRepository;
    private final ChannelMemberRepository channelMemberRepository;
    private final MessageRepository messageRepository;
    private final RegistrationInviteRepository registrationInviteRepository;
    private final SiteSettingRepository siteSettingRepository;
    private final JdbcTemplate jdbc;

    @Override
    public AdminOverviewDto getOverview() {
        AdminOverviewDto dto = new AdminOverviewDto();
        dto.setSite(getSiteSettings());
        dto.setUsers(listUsers());
        dto.setChannels(listChannels());
        dto.setDms(listDms());
        return dto;
    }

    @Override
    public SiteSettingsDto getSiteSettings() {
        var settings = siteSettingRepository.findAll();
        var map = settings.stream()
                .collect(Collectors.toMap(
                        s -> s.getSettingKey(),
                        s -> s.getSettingValue()));
        SiteSettingsDto dto = new SiteSettingsDto();
        dto.setSiteName(map.getOrDefault("site_name", "Edgechat"));
        dto.setSiteIconUrl(map.getOrDefault("site_icon_url", ""));
        return dto;
    }

    @Override
    public SiteSettingsDto updateSiteSettings(UpdateSiteSettingsRequest request) {
        if (request.getSiteName() == null || request.getSiteName().trim().isEmpty()) {
            throw new ApiError("站点名称不能为空");
        }
        siteSettingRepository.upsert("site_name", request.getSiteName().trim());
        if (request.getSiteIconUrl() != null) {
            siteSettingRepository.upsert("site_icon_url", request.getSiteIconUrl().trim());
        }
        return getSiteSettings();
    }

    @Override
    public List<InviteItemDto> listRegisterLinks() {
        var invites = registrationInviteRepository.findAll();
        return invites.stream().map(invite -> {
            InviteItemDto dto = new InviteItemDto();
            dto.setId(invite.getId());
            dto.setToken(invite.getToken());
            dto.setNote(invite.getNote());
            dto.setCreatedAt(invite.getCreatedAt());
            dto.setConsumedAt(invite.getConsumedAt());
            dto.setDeletedAt(invite.getDeletedAt());

            if (invite.getCreatedBy() != null) {
                userRepository.findById(invite.getCreatedBy())
                        .ifPresent(u -> dto.setCreatorDisplayName(u.getDisplayName()));
            }
            if (invite.getConsumedByUserId() != null) {
                userRepository.findById(invite.getConsumedByUserId())
                        .ifPresent(u -> dto.setConsumerDisplayName(u.getDisplayName()));
            }

            dto.setIsAvailable(invite.getConsumedAt() == null && invite.getDeletedAt() == null);
            return dto;
        }).toList();
    }

    @Override
    public InviteItemDto createRegisterLink(Long adminUserId, String adminDisplayName, CreateInviteRequest request) {
        String token = PasswordUtil.generateInviteToken();

        RegistrationInvite invite = new RegistrationInvite();
        invite.setToken(token);
        invite.setNote(request.getNote());
        invite.setCreatedBy(adminUserId);
        registrationInviteRepository.save(invite);

        InviteItemDto dto = new InviteItemDto();
        dto.setId(invite.getId());
        dto.setToken(invite.getToken());
        dto.setNote(invite.getNote());
        dto.setCreatedAt(invite.getCreatedAt());
        dto.setConsumedAt(invite.getConsumedAt());
        dto.setDeletedAt(invite.getDeletedAt());
        dto.setCreatorDisplayName(adminDisplayName);
        dto.setConsumerDisplayName(null);
        dto.setIsAvailable(true);
        return dto;
    }

    @Override
    public void revokeRegisterLink(Long inviteId) {
        registrationInviteRepository.softDelete(inviteId);
    }

    @Override
    public List<AdminUserItemDto> listUsers() {
        var users = userRepository.findAllNotDeleted();
        return users.stream().map(this::toAdminUserItem).toList();
    }

    @Override
    public AdminUserItemDto createUser(CreateAdminUserRequest request) {
        if (request.getUsername() == null || request.getUsername().trim().isEmpty()) {
            throw new ApiError("用户名不能为空");
        }
        if (request.getPassword() == null || request.getPassword().trim().isEmpty()) {
            throw new ApiError("密码不能为空");
        }

        var hashResult = PasswordUtil.hashPassword(request.getPassword());

        User user = new User();
        user.setUsername(request.getUsername().trim());
        user.setDisplayName(request.getDisplayName() != null ? request.getDisplayName().trim() : request.getUsername().trim());
        user.setPasswordHash(hashResult.hash());
        user.setPasswordSalt(hashResult.salt());
        user.setIsDisabled(false);
        user.setIsAdmin(false);

        try {
            userRepository.save(user);
        } catch (DataIntegrityViolationException e) {
            throw new ApiError("用户名已存在");
        }

        return toAdminUserItem(user);
    }

    @Override
    public void updateUser(Long userId, UpdateAdminUserRequest request) {
        userRepository.updateDisabled(
                userId,
                request.getIsDisabled() != null ? request.getIsDisabled() : false,
                request.getDisplayName(),
                request.getIsDisabled() != null ? request.getIsDisabled() : false);
    }

    @Override
    public void resetPassword(Long userId, ResetPasswordRequest request) {
        if (request.getPassword() == null || request.getPassword().trim().isEmpty()) {
            throw new ApiError("密码不能为空");
        }
        var hashResult = PasswordUtil.hashPassword(request.getPassword());
        userRepository.updatePassword(userId, hashResult.hash(), hashResult.salt());
    }

    @Override
    public void deleteUser(Long userId) {
        userRepository.softDelete(userId);
    }

    @Override
    public List<AdminChannelItemDto> listChannels() {
        var channels = channelRepository.findAllPublicAndPrivate();
        return channels.stream().map(channel -> {
            AdminChannelItemDto dto = new AdminChannelItemDto();
            dto.setId(channel.getId());
            dto.setName(channel.getName());
            dto.setDescription(channel.getDescription());
            dto.setAvatarKey(channel.getAvatarKey());
            dto.setAvatarUrl(channel.getAvatarKey() != null ? "/files/" + encode(channel.getAvatarKey()) : "");
            dto.setKind(channel.getKind().toApiValue());
            dto.setCreatedAt(channel.getCreatedAt());

            if (channel.getCreatedBy() != null) {
                userRepository.findById(channel.getCreatedBy())
                        .ifPresent(u -> dto.setOwnerDisplayName(u.getDisplayName()));
            }

            dto.setMemberCount(channelMemberRepository.countByChannelId(channel.getId()));
            dto.setMessageCount((int) messageRepository.countByChannelId(channel.getId()));
            return dto;
        }).toList();
    }

    @Override
    public void deleteChannel(Long channelId) {
        channelRepository.softDelete(channelId);
    }

    @Override
    public List<AdminDmItemDto> listDms() {
        var dms = channelRepository.findAllDms();
        return dms.stream().map(dm -> {
            AdminDmItemDto dto = new AdminDmItemDto();
            dto.setId(dm.getId());
            dto.setName(dm.getName());
            dto.setCreatedAt(dm.getCreatedAt());
            dto.setMessageCount((int) messageRepository.countByChannelId(dm.getId()));

            var members = channelMemberRepository.findByChannelId(dm.getId());
            String participants = members.stream()
                    .map(m -> m.getDisplayName() != null ? m.getDisplayName() : m.getUsername())
                    .collect(Collectors.joining(", "));
            dto.setParticipants(participants);

            return dto;
        }).toList();
    }

    @Override
    public List<AdminMessageSearchItemDto> searchMessages(String keyword, Long channelId, Long userId, String kind, int limit) {
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT m.id, m.content, m.attachment_name, m.created_at, ");
        sql.append("c.id AS room_id, c.name AS room_name, c.kind AS room_kind, ");
        sql.append("u.id AS sender_id, u.username AS sender_username, u.display_name AS sender_display_name ");
        sql.append("FROM messages m ");
        sql.append("JOIN channels c ON m.channel_id = c.id ");
        sql.append("LEFT JOIN users u ON m.sender_id = u.id ");
        sql.append("WHERE m.deleted_at IS NULL ");

        List<Object> params = new java.util.ArrayList<>();

        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append("AND m.content LIKE ? ");
            params.add("%" + keyword.trim() + "%");
        }
        if (channelId != null) {
            sql.append("AND m.channel_id = ? ");
            params.add(channelId);
        }
        if (userId != null) {
            sql.append("AND m.sender_id = ? ");
            params.add(userId);
        }
        if (kind != null && !kind.trim().isEmpty()) {
            sql.append("AND c.kind = ? ");
            params.add(kind);
        }

        sql.append("ORDER BY m.created_at DESC LIMIT ?");
        params.add(limit);

        return jdbc.query(sql.toString(), (rs, rowNum) -> {
            AdminMessageSearchItemDto dto = new AdminMessageSearchItemDto();
            dto.setId(rs.getLong("id"));
            dto.setContent(rs.getString("content"));
            dto.setAttachmentName(rs.getString("attachment_name"));
            dto.setCreatedAt(rs.getTimestamp("created_at") != null ? rs.getTimestamp("created_at").toLocalDateTime() : null);

            AdminMessageSearchItemDto.RoomRefDto room = new AdminMessageSearchItemDto.RoomRefDto();
            room.setId(rs.getLong("room_id"));
            room.setName(rs.getString("room_name"));
            room.setKind(rs.getString("room_kind"));
            dto.setRoom(room);

            var senderId = rs.getObject("sender_id");
            if (senderId != null) {
                AdminMessageSearchItemDto.SenderRefDto sender = new AdminMessageSearchItemDto.SenderRefDto();
                sender.setId(((Number) senderId).longValue());
                sender.setUsername(rs.getString("sender_username"));
                sender.setDisplayName(rs.getString("sender_display_name"));
                dto.setSender(sender);
            }

            return dto;
        }, params.toArray());
    }

    private AdminUserItemDto toAdminUserItem(User user) {
        AdminUserItemDto dto = new AdminUserItemDto();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setDisplayName(user.getDisplayName());
        dto.setAvatarUrl(user.getAvatarKey() != null ? "/files/" + encode(user.getAvatarKey()) : "");
        dto.setIsDisabled(user.getIsDisabled());
        dto.setCreatedAt(user.getCreatedAt());
        return dto;
    }

    private String encode(String key) {
        return URLEncoder.encode(key, StandardCharsets.UTF_8);
    }
}
