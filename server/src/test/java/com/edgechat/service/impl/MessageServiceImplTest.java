package com.edgechat.service.impl;

import com.edgechat.ApiError;
import com.edgechat.domain.Channel;
import com.edgechat.domain.Message;
import com.edgechat.domain.User;
import com.edgechat.repository.ChannelMemberRepository;
import com.edgechat.repository.ChannelRepository;
import com.edgechat.repository.MessageRepository;
import com.edgechat.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MessageServiceImplTest {

    @Mock private MessageRepository messageRepository;
    @Mock private ChannelRepository channelRepository;
    @Mock private ChannelMemberRepository channelMemberRepository;
    @Mock private UserRepository userRepository;

    private MessageServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new MessageServiceImpl(messageRepository, channelRepository, channelMemberRepository, userRepository);
    }

    @Test
    void listMessagesRejectsPrivateChannelWithoutMembership() {
        Channel channel = channel(10L, "secret", Channel.ChannelKind.private_channel);
        when(channelRepository.findById(10L)).thenReturn(Optional.of(channel));
        when(channelMemberRepository.findByChannelIdAndUserId(10L, 2L)).thenReturn(Optional.empty());

        ApiError error = assertThrows(ApiError.class,
                () -> service.listMessages(2L, false, "private", 10L, null, 30));

        assertEquals("无权访问该会话", error.getMessage());
        assertEquals(403, error.getStatus());
        verify(messageRepository, never()).findByChannelId(anyLong(), any(), anyInt());
    }

    @Test
    void listMessagesReturnsPublicMessagesInChronologicalOrder() {
        Channel channel = channel(1L, "general", Channel.ChannelKind.public_channel);
        Message newer = message(2L, 1L, "newer");
        Message older = message(1L, 1L, "older");
        User sender = user(1L, "admin", "管理员");

        when(channelRepository.findById(1L)).thenReturn(Optional.of(channel));
        when(messageRepository.findByChannelId(1L, null, 30)).thenReturn(new java.util.ArrayList<>(List.of(newer, older)));
        when(userRepository.findById(1L)).thenReturn(Optional.of(sender));

        var result = service.listMessages(1L, false, "public", 1L, null, 30);

        assertEquals("general", result.getRoom().getName());
        assertEquals(2, result.getMessages().size());
        assertEquals("older", result.getMessages().get(0).getContent());
        assertEquals("newer", result.getMessages().get(1).getContent());
    }

    @Test
    void insertMessageMapsAttachment() throws Exception {
        var attachment = new ObjectMapper().readTree("""
                {"key":"1_100-test.png","name":"test.png","type":"image/png","size":1024}
                """);
        Message saved = message(100L, 2L, "图片");
        saved.setAttachmentKey("1_100-test.png");
        saved.setAttachmentName("test.png");
        saved.setAttachmentType("image/png");
        saved.setAttachmentSize(1024L);
        when(messageRepository.save(any(Message.class))).thenReturn(saved);
        when(userRepository.findById(2L)).thenReturn(Optional.of(user(2L, "user2", "用户2")));

        var result = service.insertMessage(1L, 2L, "图片", attachment);

        assertEquals(100L, result.getId());
        assertNotNull(result.getAttachment());
        assertEquals("test.png", result.getAttachment().getName());
        assertEquals("/files/1_100-test.png", result.getAttachment().getUrl());
    }

    private Channel channel(Long id, String name, Channel.ChannelKind kind) {
        Channel channel = new Channel();
        channel.setId(id);
        channel.setName(name);
        channel.setDescription("");
        channel.setKind(kind);
        return channel;
    }

    private Message message(Long id, Long senderId, String content) {
        Message message = new Message();
        message.setId(id);
        message.setChannelId(1L);
        message.setSenderId(senderId);
        message.setContent(content);
        message.setCreatedAt(LocalDateTime.now());
        return message;
    }

    private User user(Long id, String username, String displayName) {
        User user = new User();
        user.setId(id);
        user.setUsername(username);
        user.setDisplayName(displayName);
        return user;
    }
}
