package com.edgechat.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class FriendRequestDto {
    private Long id;
    private UserBriefDto fromUser;
    private UserBriefDto toUser;
    private String status;
    private String message;
    private LocalDateTime createdAt;
}
