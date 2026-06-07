package com.edgechat.dto;

import lombok.Data;
import java.util.List;

@Data
public class BootstrapDto {
    private List<UserBriefDto> users;
    private List<ChannelItemDto> channels;
    private List<ChannelItemDto> publicChannels;
    private List<DmItemDto> dms;
    private List<FriendRequestDto> friends;
    private List<FriendRequestDto> friendRequests;
}
