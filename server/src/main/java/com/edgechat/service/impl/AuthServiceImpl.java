package com.edgechat.service.impl;

import com.edgechat.ApiError;
import com.edgechat.config.EdgechatProperties;
import com.edgechat.domain.User;
import com.edgechat.dto.SessionDto;
import com.edgechat.dto.request.ChangePasswordRequest;
import com.edgechat.dto.request.LoginRequest;
import com.edgechat.infra.SessionStore;
import com.edgechat.repository.UserRepository;
import com.edgechat.security.PasswordUtil;
import com.edgechat.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final Duration SESSION_TTL = Duration.ofDays(7);

    private final UserRepository userRepository;
    private final SessionStore sessionStore;
    private final EdgechatProperties properties;

    @Override
    public SessionDto login(LoginRequest request) {
        String username = request.getUsername() != null ? request.getUsername().trim() : "";
        String password = request.getPassword() != null ? request.getPassword() : "";
        if (username.isEmpty() || password.isEmpty()) {
            throw new ApiError("请输入用户名和密码");
        }

        var user = userRepository.findByUsername(username);
        if (user.isEmpty() || Boolean.TRUE.equals(user.get().getIsDisabled())) {
            throw new ApiError("账号或密码错误", 401);
        }

        if (!PasswordUtil.verifyPassword(password, user.get().getPasswordHash(), user.get().getPasswordSalt())) {
            throw new ApiError("账号或密码错误", 401);
        }

        return createAndStoreSession(user.get());
    }

    @Override
    public SessionDto getSession(String token) {
        return sessionStore.get(token);
    }

    @Override
    public void logout(String token) {
        sessionStore.delete(token);
    }

    @Override
    public void changePassword(Long userId, ChangePasswordRequest request) {
        String currentPassword = request.getCurrentPassword() != null ? request.getCurrentPassword() : "";
        String newPassword = request.getNewPassword() != null ? request.getNewPassword() : "";
        if (currentPassword.isEmpty() || newPassword.isEmpty()) {
            throw new ApiError("请填写完整密码");
        }

        var user = userRepository.findById(userId);
        if (user.isEmpty()) {
            throw new ApiError("用户不存在", 404);
        }

        if (!PasswordUtil.verifyPassword(currentPassword, user.get().getPasswordHash(), user.get().getPasswordSalt())) {
            throw new ApiError("当前密码不正确");
        }

        var hashResult = PasswordUtil.hashPassword(newPassword);
        userRepository.updatePassword(userId, hashResult.hash(), hashResult.salt());
    }

    @Override
    public SessionDto validateSession(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }

        SessionDto session = sessionStore.get(token);
        if (session == null) {
            return null;
        }

        var userOpt = userRepository.findById(session.getUserId());
        if (userOpt.isEmpty()) {
            sessionStore.delete(token);
            return null;
        }

        User user = userOpt.get();
        if (user.getDeletedAt() != null || Boolean.TRUE.equals(user.getIsDisabled())) {
            sessionStore.delete(token);
            return null;
        }

        int dbVersion = user.getSessionVersion() != null ? user.getSessionVersion() : 0;
        int sessionVersion = session.getSessionVersion() != null ? session.getSessionVersion() : 0;
        if (sessionVersion != dbVersion) {
            sessionStore.delete(token);
            return null;
        }

        boolean isAdmin = isAdminUser(user);
        SessionDto refreshed = new SessionDto();
        refreshed.setToken(token);
        refreshed.setUserId(session.getUserId());
        refreshed.setUsername(session.getUsername());
        refreshed.setDisplayName(user.getDisplayName());
        refreshed.setAvatarUrl(user.getAvatarKey() != null ? "/files/" + encode(user.getAvatarKey()) : "");
        refreshed.setIsAdmin(isAdmin);
        refreshed.setSessionVersion(dbVersion);

        if (!refreshed.getIsAdmin().equals(session.getIsAdmin()) || !refreshed.getSessionVersion().equals(session.getSessionVersion())) {
            sessionStore.put(token, refreshed, SESSION_TTL);
        }

        return refreshed;
    }

    public SessionDto createAndStoreSession(User user) {
        String token = PasswordUtil.generateToken();
        boolean isAdmin = isAdminUser(user);

        SessionDto session = new SessionDto();
        session.setToken(token);
        session.setUserId(user.getId());
        session.setUsername(user.getUsername());
        session.setDisplayName(user.getDisplayName());
        session.setAvatarUrl(user.getAvatarKey() != null ? "/files/" + encode(user.getAvatarKey()) : "");
        session.setIsAdmin(isAdmin);
        session.setSessionVersion(user.getSessionVersion() != null ? user.getSessionVersion() : 0);

        sessionStore.put(token, session, SESSION_TTL);
        return session;
    }

    public SessionDto refreshSession(SessionDto session) {
        var userOpt = userRepository.findById(session.getUserId());
        if (userOpt.isEmpty()) {
            return session;
        }
        User user = userOpt.get();
        SessionDto fresh = new SessionDto();
        fresh.setToken(session.getToken());
        fresh.setUserId(session.getUserId());
        fresh.setUsername(session.getUsername());
        fresh.setDisplayName(user.getDisplayName());
        fresh.setAvatarUrl(user.getAvatarKey() != null ? "/files/" + encode(user.getAvatarKey()) : "");
        fresh.setIsAdmin(isAdminUser(user));
        fresh.setSessionVersion(user.getSessionVersion() != null ? user.getSessionVersion() : 0);
        sessionStore.put(session.getToken(), fresh, SESSION_TTL);
        return fresh;
    }

    private boolean isAdminUser(User user) {
        if (Boolean.TRUE.equals(user.getIsAdmin())) {
            return true;
        }
        List<String> admins = Arrays.stream(properties.getAdminUsernames().split(","))
                .map(String::trim)
                .map(String::toLowerCase)
                .filter(s -> !s.isEmpty())
                .toList();
        return admins.contains(user.getUsername().toLowerCase());
    }

    private String encode(String key) {
        return java.net.URLEncoder.encode(key, java.nio.charset.StandardCharsets.UTF_8);
    }
}
