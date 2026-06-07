package com.edgechat.domain;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Message {
    private Long id;
    private Long channelId;
    private Long senderId;
    private String content;
    private String attachmentKey;
    private String attachmentName;
    private String attachmentType;
    private Long attachmentSize;
    private LocalDateTime createdAt;
    private LocalDateTime deletedAt;
}
