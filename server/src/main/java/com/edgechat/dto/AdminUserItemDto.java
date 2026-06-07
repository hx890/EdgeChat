package com.edgechat.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class AdminUserItemDto {
    private Long id;
    private String username;
    private String displayName;
    private String avatarUrl;
    private Boolean isDisabled;
    private LocalDateTime createdAt;
}
