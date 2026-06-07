package com.edgechat.dto;

import lombok.Data;
import java.util.List;

@Data
public class AdminOverviewDto {
    private SiteSettingsDto site;
    private List<AdminUserItemDto> users;
    private List<AdminChannelItemDto> channels;
    private List<AdminDmItemDto> dms;
}
