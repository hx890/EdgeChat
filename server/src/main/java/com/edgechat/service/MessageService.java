package com.edgechat.service;

import com.edgechat.dto.MessageDto;
import com.edgechat.dto.MessagesResponseDto;

public interface MessageService {
    MessagesResponseDto listMessages(Long userId, boolean isAdmin, String kind, Long roomId, Long before, int limit);
    MessageDto insertMessage(Long channelId, Long senderId, String content, Object attachment);
}
