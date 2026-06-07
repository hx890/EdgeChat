package com.edgechat.domain;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class User {
    private Long id;
    private String username;
    private String displayName;
    private String passwordHash;
    private String passwordSalt;
    private String avatarKey;
    private Long registrationInviteId;
    private Boolean isDisabled;
    private Boolean isAdmin;
    private Integer sessionVersion;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;
}
