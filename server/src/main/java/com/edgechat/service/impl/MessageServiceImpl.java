package com.edgechat.service.impl;

import com.edgechat.ApiError;
import com.edgechat.domain.Channel;
import com.edgechat.domain.Message;
import com.edgechat.dto.AttachmentDto;
import com.edgechat.dto.MessageDto;
import com.edgechat.dto.MessagesResponseDto;
import com.edgechat.dto.UserBriefDto;
import com.fasterxml.jackson.databind.JsonNode;
import com.edgechat.repository.ChannelMemberRepository;
import com.edgechat.repository.ChannelRepository;
import com.edgechat.repository.MessageRepository;
import com.edgechat.repository.UserRepository;
import com.edgechat.service.MessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Collections;

@Service
@RequiredArgsConstructor
public class MessageServiceImpl implements MessageService {

    private final MessageRepository messageRepository;
    private final ChannelRepository channelRepository;
    private final ChannelMemberRepository channelMemberRepository;
    private final UserRepository userRepository;

    @Override
    public MessagesResponseDto listMessages(Long userId, boolean isAdmin, String kind, Long roomId, Long before, int limit) {
        if (kind == null || roomId == null) {
            throw new ApiError("参数无效");
        }

        var channel = channelRepository.findById(roomId);
        if (channel.isEmpty() || channel.get().getDeletedAt() != null) {
            throw new ApiError("参数无效");
        }

        Channel ch = channel.get();
        String channelKind = ch.getKind().toApiValue();
        if (!channelKind.equals(kind)) {
            throw new ApiError("参数无效");
        }

        if (!isAdmin) {
            if (ch.getKind() == Channel.ChannelKind.dm || ch.getKind() == Channel.ChannelKind.private_channel) {
                var membership = channelMemberRepository.findByChannelIdAndUserId(roomId, userId);
                if (membership.isEmpty()) {
                    throw new ApiError("无权访问该会话", 403);
                }
            }
        }

        var messages = messageRepository.findByChannelId(roomId, before, limit);
        Collections.reverse(messages);

        var roomRef = new MessagesResponseDto.RoomRefDto();
        roomRef.setId(ch.getId());
        roomRef.setKind(ch.getKind().toApiValue());
        roomRef.setName(ch.getName());
        roomRef.setDescription(ch.getDescription());

        var result = new MessagesResponseDto();
        result.setRoom(roomRef);
        result.setMessages(messages.stream().map(this::toMessageDto).toList());
        return result;
    }

    @Override
    public MessageDto insertMessage(Long channelId, Long senderId, String content, Object attachment) {
        Message msg = new Message();
        msg.setChannelId(channelId);
        msg.setSenderId(senderId);
        msg.setContent(content != null ? content : "");

        if (attachment instanceof JsonNode node && !node.isNull()) {
            if (node.has("key")) msg.setAttachmentKey(node.get("key").asText());
            if (node.has("name")) msg.setAttachmentName(node.get("name").asText());
            if (node.has("type")) msg.setAttachmentType(node.get("type").asText());
            if (node.has("size")) msg.setAttachmentSize(node.get("size").asLong());
        }

        msg = messageRepository.save(msg);
        return toMessageDto(msg);
    }

    private MessageDto toMessageDto(Message msg) {
        var dto = new MessageDto();
        dto.setId(msg.getId());
        dto.setContent(msg.getContent());
        dto.setCreatedAt(msg.getCreatedAt());

        var sender = userRepository.findById(msg.getSenderId());
        if (sender.isPresent()) {
            var brief = new UserBriefDto();
            brief.setId(sender.get().getId());
            brief.setUsername(sender.get().getUsername());
            brief.setDisplayName(sender.get().getDisplayName());
            brief.setAvatarUrl(sender.get().getAvatarKey() != null ? "/files/" + encode(sender.get().getAvatarKey()) : "");
            dto.setSender(brief);
        }

        if (msg.getAttachmentKey() != null) {
            var att = new AttachmentDto();
            att.setKey(msg.getAttachmentKey());
            att.setName(msg.getAttachmentName());
            att.setType(msg.getAttachmentType());
            att.setSize(msg.getAttachmentSize());
            att.setUrl("/files/" + encode(msg.getAttachmentKey()));
            dto.setAttachment(att);
        }

        return dto;
    }

    private String encode(String key) {
        return URLEncoder.encode(key, StandardCharsets.UTF_8);
    }
}
