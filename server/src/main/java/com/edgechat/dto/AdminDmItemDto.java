package com.edgechat.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class AdminDmItemDto {
    private Long id;
    private String name;
    private String participants;
    private LocalDateTime createdAt;
    private Integer messageCount;
}
