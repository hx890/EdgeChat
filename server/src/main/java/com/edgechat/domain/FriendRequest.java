package com.edgechat.domain;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class FriendRequest {
    private Long id;
    private Long fromUserId;
    private Long toUserId;
    private String status;
    private String message;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private String fromUsername;
    private String fromDisplayName;
    private String fromAvatarKey;
    private String toUsername;
    private String toDisplayName;
    private String toAvatarKey;
}
