package com.edgechat.dto.request;

import lombok.Data;

@Data
public class UpdateSiteSettingsRequest {
    private String siteName;
    private String siteIconUrl;
}
