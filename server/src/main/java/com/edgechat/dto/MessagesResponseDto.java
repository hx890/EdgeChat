package com.edgechat.dto;

import lombok.Data;
import java.util.List;

@Data
public class MessagesResponseDto {
    private RoomRefDto room;
    private List<MessageDto> messages;

    @Data
    public static class RoomRefDto {
        private Long id;
        private String kind;
        private String name;
        private String description;
    }
}
