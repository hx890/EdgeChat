package com.edgechat.repository;

import com.edgechat.domain.PendingR2Delete;
import java.util.List;

public interface PendingR2DeleteRepository {
    void save(PendingR2Delete pending);
    List<PendingR2Delete> findRetryable(int maxRetry);
    void incrementRetry(String objectKey, String lastError);
    void delete(String objectKey);
}
