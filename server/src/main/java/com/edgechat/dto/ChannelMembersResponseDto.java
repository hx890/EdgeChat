package com.edgechat.dto;

import lombok.Data;
import java.util.List;

@Data
public class ChannelMembersResponseDto {
    private RoomInfoDto room;
    private List<ChannelMemberDto> members;
}
