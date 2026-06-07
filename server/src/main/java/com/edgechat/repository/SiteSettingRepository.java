package com.edgechat.repository;

import com.edgechat.domain.SiteSetting;
import java.util.List;

public interface SiteSettingRepository {
    List<SiteSetting> findAll();
    void upsert(String key, String value);
}
