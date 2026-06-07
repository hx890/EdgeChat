package com.edgechat.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class AdminMessageSearchItemDto {
    private Long id;
    private String content;
    private String attachmentName;
    private LocalDateTime createdAt;
    private RoomRefDto room;
    private SenderRefDto sender;

    @Data
    public static class RoomRefDto {
        private Long id;
        private String name;
        private String kind;
    }

    @Data
    public static class SenderRefDto {
        private Long id;
        private String username;
        private String displayName;
    }
}
