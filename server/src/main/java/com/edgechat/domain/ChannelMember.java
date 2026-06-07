package com.edgechat.domain;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ChannelMember {
    private Long channelId;
    private Long userId;
    private MemberRole role;
    private Long invitedBy;
    private LocalDateTime joinedAt;
    private String username;
    private String displayName;
    private String avatarKey;

    public enum MemberRole {
        owner, admin, member
    }
}
