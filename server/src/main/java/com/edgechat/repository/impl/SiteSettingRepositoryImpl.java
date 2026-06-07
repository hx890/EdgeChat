package com.edgechat.repository.impl;

import com.edgechat.domain.SiteSetting;
import com.edgechat.repository.SiteSettingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class SiteSettingRepositoryImpl implements SiteSettingRepository {

    private final JdbcTemplate jdbc;

    private final RowMapper<SiteSetting> rowMapper = (rs, rowNum) -> {
        SiteSetting s = new SiteSetting();
        s.setSettingKey(rs.getString("setting_key"));
        s.setSettingValue(rs.getString("setting_value"));
        s.setUpdatedAt(TimestampHelper.getLocalDateTime(rs, "updated_at"));
        return s;
    };

    @Override
    public List<SiteSetting> findAll() {
        return jdbc.query("SELECT setting_key, setting_value, updated_at FROM site_settings", rowMapper);
    }

    @Override
    public void upsert(String key, String value) {
        int updated = jdbc.update(
                "UPDATE site_settings SET setting_value = ?, updated_at = datetime('now') WHERE setting_key = ?",
                value, key);
        if (updated == 0) {
            jdbc.update(
                    "INSERT INTO site_settings (setting_key, setting_value, updated_at) VALUES (?, ?, datetime('now'))",
                    key, value);
        }
    }
}
