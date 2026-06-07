package com.edgechat.repository.impl;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

final class TimestampHelper {

    private static final DateTimeFormatter[] FORMATTERS = {
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSSSSS"),
            DateTimeFormatter.ISO_LOCAL_DATE_TIME,
    };

    private TimestampHelper() {}

    static LocalDateTime getLocalDateTime(ResultSet rs, String column) throws SQLException {
        String value = rs.getString(column);
        if (value == null || value.isBlank()) return null;
        for (var fmt : FORMATTERS) {
            try {
                return LocalDateTime.parse(value.replace("T", " ").replace("Z", "").trim(), fmt);
            } catch (DateTimeParseException ignored) {}
        }
        try {
            return LocalDateTime.parse(value.trim().replace(" ", "T"));
        } catch (DateTimeParseException ignored) {}
        return null;
    }
}
