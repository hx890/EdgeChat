package com.edgechat.service.impl;

import com.edgechat.config.EdgechatProperties;
import com.edgechat.domain.PendingR2Delete;
import com.edgechat.infra.FileStorage;
import com.edgechat.repository.PendingR2DeleteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GcServiceImplTest {

    @Mock private JdbcTemplate jdbc;
    @Mock private EdgechatProperties properties;
    @Mock private FileStorage fileStorage;
    @Mock private PendingR2DeleteRepository pendingR2DeleteRepository;

    private GcServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new GcServiceImpl(jdbc, properties, fileStorage, pendingR2DeleteRepository);
        when(properties.getGcBatchSize()).thenReturn(500);
        when(properties.getGcMaxBatchesPerRun()).thenReturn(1);
        when(properties.getMessageRetentionDays()).thenReturn(7);
        when(properties.getSoftDeleteRetentionDays()).thenReturn(60);
        when(properties.getR2DeleteMaxRetry()).thenReturn(8);
        when(jdbc.update(anyString(), any(Object.class), anyInt())).thenReturn(0);
        when(jdbc.update(anyString(), any(Object.class))).thenReturn(0);
        when(jdbc.queryForList(anyString(), eq(Long.class), any())).thenReturn(List.of());
    }

    @Test
    void runScheduledGcDeletesRetryablePendingFiles() {
        PendingR2Delete pending = new PendingR2Delete();
        pending.setObjectKey("old-file.png");
        when(pendingR2DeleteRepository.findRetryable(8)).thenReturn(List.of(pending));

        service.runScheduledGc();

        verify(fileStorage).delete("old-file.png");
        verify(pendingR2DeleteRepository).delete("old-file.png");
    }

    @Test
    void runScheduledGcIncrementsRetryWhenFileDeleteFails() {
        PendingR2Delete pending = new PendingR2Delete();
        pending.setObjectKey("old-file.png");
        when(pendingR2DeleteRepository.findRetryable(8)).thenReturn(List.of(pending));
        doThrow(new RuntimeException("disk error")).when(fileStorage).delete("old-file.png");

        service.runScheduledGc();

        verify(pendingR2DeleteRepository).incrementRetry("old-file.png", "disk error");
    }
}
