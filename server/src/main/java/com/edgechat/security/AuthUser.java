package com.edgechat.security;

import lombok.Data;

@Data
public class AuthUser {
    private Long userId;
    private String username;
    private String displayName;
    private String avatarUrl;
    private Boolean isAdmin;
    private Integer sessionVersion;

    public AuthUser() {}

    public AuthUser(Long userId, String username, String displayName, String avatarUrl, Boolean isAdmin, Integer sessionVersion) {
        this.userId = userId;
        this.username = username;
        this.displayName = displayName;
        this.avatarUrl = avatarUrl;
        this.isAdmin = isAdmin;
        this.sessionVersion = sessionVersion;
    }

    public boolean isAdmin() {
        return isAdmin != null && isAdmin;
    }
}
