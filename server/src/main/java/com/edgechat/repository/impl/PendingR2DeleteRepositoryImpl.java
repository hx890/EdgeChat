package com.edgechat.repository.impl;

import com.edgechat.domain.PendingR2Delete;
import com.edgechat.repository.PendingR2DeleteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class PendingR2DeleteRepositoryImpl implements PendingR2DeleteRepository {

    private final JdbcTemplate jdbc;

    private final RowMapper<PendingR2Delete> rowMapper = (rs, rowNum) -> {
        PendingR2Delete p = new PendingR2Delete();
        p.setObjectKey(rs.getString("object_key"));
        p.setRetryCount(rs.getInt("retry_count"));
        String nextRetry = rs.getString("next_retry_at");
        p.setNextRetryAt(nextRetry != null ? LocalDateTime.parse(nextRetry.replace(" ", "T")) : null);
        p.setLastError(rs.getString("last_error"));
        String createdAt = rs.getString("created_at");
        p.setCreatedAt(createdAt != null ? LocalDateTime.parse(createdAt.replace(" ", "T")) : null);
        String updatedAt = rs.getString("updated_at");
        p.setUpdatedAt(updatedAt != null ? LocalDateTime.parse(updatedAt.replace(" ", "T")) : null);
        return p;
    };

    @Override
    public void save(PendingR2Delete pending) {
        jdbc.update(
                "INSERT OR IGNORE INTO pending_r2_delete (object_key, retry_count, next_retry_at, last_error) VALUES (?, ?, ?, ?)",
                pending.getObjectKey(),
                pending.getRetryCount() != null ? pending.getRetryCount() : 0,
                pending.getNextRetryAt(),
                pending.getLastError()
        );
    }

    @Override
    public List<PendingR2Delete> findRetryable(int maxRetry) {
        return jdbc.query(
                "SELECT * FROM pending_r2_delete WHERE retry_count < ? AND next_retry_at <= datetime('now') ORDER BY next_retry_at ASC",
                rowMapper, maxRetry
        );
    }

    @Override
    public void incrementRetry(String objectKey, String lastError) {
        int newRetryCount = jdbc.queryForObject(
                "SELECT retry_count + 1 FROM pending_r2_delete WHERE object_key = ?",
                Integer.class, objectKey);
        long delayMinutes = (long) Math.pow(2, newRetryCount);
        String nextRetry = LocalDateTime.now().plusMinutes(delayMinutes).toString();
        jdbc.update(
                "UPDATE pending_r2_delete SET retry_count = ?, last_error = ?, next_retry_at = ?, updated_at = datetime('now') WHERE object_key = ?",
                newRetryCount, lastError, nextRetry, objectKey);
    }

    @Override
    public void delete(String objectKey) {
        jdbc.update("DELETE FROM pending_r2_delete WHERE object_key = ?", objectKey);
    }
}
