package com.edgechat.dto.request;

import lombok.Data;
import java.util.List;

@Data
public class InviteMembersRequest {
    private List<Long> memberUserIds;
    private List<Long> userIds;
}
