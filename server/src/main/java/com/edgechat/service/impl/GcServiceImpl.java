package com.edgechat.service.impl;

import com.edgechat.config.EdgechatProperties;
import com.edgechat.domain.PendingR2Delete;
import com.edgechat.infra.FileStorage;
import com.edgechat.repository.PendingR2DeleteRepository;
import com.edgechat.service.GcService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class GcServiceImpl implements GcService {

    private final JdbcTemplate jdbc;
    private final EdgechatProperties properties;
    private final FileStorage fileStorage;
    private final PendingR2DeleteRepository pendingR2DeleteRepository;

    @Override
    @Scheduled(cron = "0 0 19 * * ?", zone = "UTC")
    public void runScheduledGc() {
        log.info("GC: Starting scheduled garbage collection");
        gcMessages();
        gcInvites();
        gcChannels();
        gcUsers();
        gcPendingFiles();
        log.info("GC: Completed scheduled garbage collection");
    }

    private void gcMessages() {
        int batchSize = properties.getGcBatchSize();
        int maxBatches = properties.getGcMaxBatchesPerRun();
        int retentionDays = properties.getMessageRetentionDays();
        String cutoff = LocalDateTime.now().minusDays(retentionDays).toString();
        int total = 0;

        for (int i = 0; i < maxBatches; i++) {
            int deleted = jdbc.update(
                    "DELETE FROM messages WHERE id IN (SELECT id FROM messages WHERE deleted_at IS NOT NULL AND deleted_at < ? LIMIT ?)",
                    cutoff, batchSize);
            total += deleted;
            if (deleted < batchSize) break;
        }
        log.info("GC: Hard deleted {} expired messages", total);
    }

    private void gcInvites() {
        int retentionDays = properties.getSoftDeleteRetentionDays();
        String cutoff = LocalDateTime.now().minusDays(retentionDays).toString();
        int deleted = jdbc.update(
                "DELETE FROM registration_invites WHERE deleted_at IS NOT NULL AND deleted_at < ?",
                cutoff);
        log.info("GC: Hard deleted {} expired invites", deleted);
    }

    private void gcChannels() {
        int retentionDays = properties.getSoftDeleteRetentionDays();
        String cutoff = LocalDateTime.now().minusDays(retentionDays).toString();
        var channels = jdbc.queryForList(
                "SELECT id FROM channels WHERE deleted_at IS NOT NULL AND deleted_at < ?",
                Long.class, cutoff);
        for (var channelId : channels) {
            jdbc.update("DELETE FROM channel_members WHERE channel_id = ?", channelId);
            jdbc.update("DELETE FROM messages WHERE channel_id = ?", channelId);
            jdbc.update("DELETE FROM channels WHERE id = ?", channelId);
        }
        log.info("GC: Hard deleted {} expired channels", channels.size());
    }

    private void gcUsers() {
        int retentionDays = properties.getSoftDeleteRetentionDays();
        String cutoff = LocalDateTime.now().minusDays(retentionDays).toString();
        var users = jdbc.queryForList(
                "SELECT id FROM users WHERE deleted_at IS NOT NULL AND deleted_at < ?",
                Long.class, cutoff);
        for (var userId : users) {
            jdbc.update("DELETE FROM channel_members WHERE user_id = ?", userId);
            jdbc.update("DELETE FROM messages WHERE sender_id = ?", userId);
            jdbc.update("DELETE FROM users WHERE id = ?", userId);
        }
        log.info("GC: Hard deleted {} expired users", users.size());
    }

    private void gcPendingFiles() {
        int maxRetry = properties.getR2DeleteMaxRetry();
        var pending = pendingR2DeleteRepository.findRetryable(maxRetry);
        int deleted = 0;
        int failed = 0;
        for (PendingR2Delete item : pending) {
            try {
                fileStorage.delete(item.getObjectKey());
                pendingR2DeleteRepository.delete(item.getObjectKey());
                deleted++;
            } catch (Exception e) {
                pendingR2DeleteRepository.incrementRetry(item.getObjectKey(), e.getMessage());
                failed++;
            }
        }
        log.info("GC: Processed pending file deletes: {} deleted, {} failed", deleted, failed);
    }
}
