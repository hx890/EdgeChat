package com.edgechat.controller;

import com.edgechat.ApiError;
import com.edgechat.domain.User;
import com.edgechat.dto.ApiResponse;
import com.edgechat.dto.SiteSettingsDto;
import com.edgechat.dto.request.RegisterRequest;
import com.edgechat.repository.RegistrationInviteRepository;
import com.edgechat.repository.UserRepository;
import com.edgechat.security.PasswordUtil;
import com.edgechat.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequiredArgsConstructor
public class PublicController {

    private final UserService userService;
    private final RegistrationInviteRepository inviteRepository;
    private final UserRepository userRepository;

    @GetMapping("/api/health")
    public ResponseEntity<Map<String, Boolean>> health() {
        return ResponseEntity.ok(Map.of("ok", true));
    }

    @GetMapping("/api/site")
    public ResponseEntity<Map<String, SiteSettingsDto>> getSite() {
        SiteSettingsDto site = userService.getSiteSettings();
        return ResponseEntity.ok(Map.of("site", site));
    }

    @GetMapping("/api/register-links/{token}")
    public ResponseEntity<?> getRegisterLink(@PathVariable String token) {
        if (token == null || token.isBlank()) {
            throw new ApiError("注册链接不存在", 404);
        }

        var invite = inviteRepository.findByToken(token);
        if (invite.isEmpty() || invite.get().getDeletedAt() != null || invite.get().getConsumedAt() != null) {
            throw new ApiError("注册链接已失效", 404);
        }

        SiteSettingsDto site = userService.getSiteSettings();
        return ResponseEntity.ok(Map.of(
                "site", site,
                "invite", Map.of(
                        "note", invite.get().getNote() != null ? invite.get().getNote() : "",
                        "createdAt", invite.get().getCreatedAt()
                )
        ));
    }

    @PostMapping("/api/register-links/{token}/register")
    public ResponseEntity<ApiResponse> registerWithInvite(
            @PathVariable String token,
            @RequestBody RegisterRequest request) {
        if (token == null || token.isBlank()) {
            throw new ApiError("注册链接不存在", 404);
        }

        String username = request.getUsername() != null ? request.getUsername().trim() : "";
        String password = request.getPassword() != null ? request.getPassword() : "";
        String displayName = request.getDisplayName() != null ? request.getDisplayName().trim() : "";
        if (username.isEmpty() || password.isEmpty()) {
            throw new ApiError("用户名和密码不能为空");
        }
        if (displayName.isEmpty()) {
            displayName = username;
        }

        var invite = inviteRepository.findByToken(token);
        if (invite.isEmpty() || invite.get().getDeletedAt() != null || invite.get().getConsumedAt() != null) {
            throw new ApiError("注册链接已失效", 400);
        }

        var hashResult = PasswordUtil.hashPassword(password);

        User user = new User();
        user.setUsername(username);
        user.setDisplayName(displayName);
        user.setPasswordHash(hashResult.hash());
        user.setPasswordSalt(hashResult.salt());
        user.setRegistrationInviteId(invite.get().getId());
        user.setIsDisabled(false);
        user.setIsAdmin(false);

        try {
            userRepository.save(user);
        } catch (Exception e) {
            if (e.getMessage() != null && e.getMessage().contains("users_username_key")) {
                throw new ApiError("用户名已存在或注册链接已被使用");
            }
            throw e;
        }

        inviteRepository.markConsumed(invite.get().getId(), user.getId());

        return ResponseEntity.ok(ApiResponse.ok());
    }
}
