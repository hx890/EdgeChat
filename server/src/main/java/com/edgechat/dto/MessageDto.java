package com.edgechat.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class MessageDto {
    private Long id;
    private String content;
    private LocalDateTime createdAt;
    private UserBriefDto sender;
    private AttachmentDto attachment;
}
