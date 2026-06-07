package com.edgechat.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class InviteItemDto {
    private Long id;
    private String token;
    private String note;
    private LocalDateTime createdAt;
    private LocalDateTime consumedAt;
    private LocalDateTime deletedAt;
    private String creatorDisplayName;
    private String consumerDisplayName;
    private Boolean isAvailable;
}
