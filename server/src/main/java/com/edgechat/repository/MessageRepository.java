package com.edgechat.repository;

import com.edgechat.domain.Message;
import java.util.List;
import java.util.Optional;

public interface MessageRepository {
    Optional<Message> findById(Long messageId);
    List<Message> findByChannelId(Long channelId, Long beforeId, int limit);
    Message save(Message message);
    void softDeleteExpired(int retentionDays, int batchSize);
    long countByChannelId(Long channelId);
}
