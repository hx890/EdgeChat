package com.edgechat.dto;

import lombok.Data;
import java.util.List;

@Data
public class ChannelsResponseDto {
    private List<ChannelItemDto> channels;
    private List<ChannelItemDto> publicChannels;
    private List<ChannelItemDto> privateChannels;
}
