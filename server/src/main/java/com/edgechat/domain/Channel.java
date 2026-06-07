package com.edgechat.domain;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Channel {
    private Long id;
    private String name;
    private String description;
    private String avatarKey;
    private ChannelKind kind;
    private String dmKey;
    private Long createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime deletedAt;

    public enum ChannelKind {
        public_channel, private_channel, dm;

        public String toApiValue() {
            return switch (this) {
                case public_channel -> "public";
                case private_channel -> "private";
                case dm -> "dm";
            };
        }

        public static ChannelKind fromApiValue(String value) {
            return switch (value) {
                case "public" -> public_channel;
                case "private" -> private_channel;
                case "dm" -> dm;
                default -> throw new IllegalArgumentException("Invalid channel kind: " + value);
            };
        }
    }
}
