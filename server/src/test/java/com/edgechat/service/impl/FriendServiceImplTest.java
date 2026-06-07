package com.edgechat.service.impl;

import com.edgechat.ApiError;
import com.edgechat.domain.Channel;
import com.edgechat.domain.FriendRequest;
import com.edgechat.domain.Message;
import com.edgechat.domain.User;
import com.edgechat.repository.ChannelMemberRepository;
import com.edgechat.repository.ChannelRepository;
import com.edgechat.repository.FriendRequestRepository;
import com.edgechat.repository.MessageRepository;
import com.edgechat.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FriendServiceImplTest {

    @Mock private FriendRequestRepository friendRequestRepository;
    @Mock private UserRepository userRepository;
    @Mock private ChannelRepository channelRepository;
    @Mock private ChannelMemberRepository channelMemberRepository;
    @Mock private MessageRepository messageRepository;

    private FriendServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new FriendServiceImpl(
                friendRequestRepository,
                userRepository,
                channelRepository,
                channelMemberRepository,
                messageRepository);
    }

    @Test
    void sendRequestRejectsSelf() {
        when(userRepository.findByUsername("user1")).thenReturn(Optional.of(user(1L, "user1")));

        ApiError error = assertThrows(ApiError.class,
                () -> service.sendRequest(1L, "user1", "hello"));

        assertEquals("不能添加自己为好友", error.getMessage());
    }

    @Test
    void sendRequestSavesPendingRequest() {
        when(userRepository.findByUsername("user2")).thenReturn(Optional.of(user(2L, "user2")));
        when(friendRequestRepository.areFriends(1L, 2L)).thenReturn(false);
        when(friendRequestRepository.findPendingBetween(1L, 2L)).thenReturn(Optional.empty());
        when(friendRequestRepository.findPendingBetween(2L, 1L)).thenReturn(Optional.empty());
        when(friendRequestRepository.save(any(FriendRequest.class))).thenAnswer(invocation -> {
            FriendRequest request = invocation.getArgument(0);
            request.setId(5L);
            return request;
        });
        when(friendRequestRepository.findById(5L)).thenReturn(Optional.empty());

        var result = service.sendRequest(1L, "user2", "hi");

        ArgumentCaptor<FriendRequest> captor = ArgumentCaptor.forClass(FriendRequest.class);
        verify(friendRequestRepository).save(captor.capture());
        assertEquals(1L, captor.getValue().getFromUserId());
        assertEquals(2L, captor.getValue().getToUserId());
        assertEquals("pending", captor.getValue().getStatus());
        assertEquals("hi", result.getMessage());
    }

    @Test
    void acceptRequestCreatesDmAndSystemMessage() {
        FriendRequest request = friendRequest(9L, 1L, 2L, "pending");
        Channel dm = new Channel();
        dm.setId(20L);
        dm.setName("1:2");
        dm.setDmKey("1:2");
        dm.setKind(Channel.ChannelKind.dm);
        dm.setDescription("");

        when(friendRequestRepository.findById(9L)).thenReturn(Optional.of(request));
        when(channelRepository.findDmByDmKey("1:2")).thenReturn(Optional.empty());
        when(channelRepository.save(any(Channel.class))).thenReturn(dm);

        service.acceptRequest(9L, 2L);

        verify(friendRequestRepository).updateStatus(9L, "accepted");
        verify(channelMemberRepository).save(20L, 1L, "member", null);
        verify(channelMemberRepository).save(20L, 2L, "member", null);
        verify(messageRepository).save(any(Message.class));
    }

    @Test
    void deleteFriendRejectsNonFriend() {
        when(friendRequestRepository.areFriends(1L, 2L)).thenReturn(false);

        ApiError error = assertThrows(ApiError.class, () -> service.deleteFriend(1L, 2L));

        assertEquals("不是好友关系", error.getMessage());
        assertEquals(404, error.getStatus());
    }

    private User user(Long id, String username) {
        User user = new User();
        user.setId(id);
        user.setUsername(username);
        user.setDisplayName(username);
        return user;
    }

    private FriendRequest friendRequest(Long id, Long fromUserId, Long toUserId, String status) {
        FriendRequest request = new FriendRequest();
        request.setId(id);
        request.setFromUserId(fromUserId);
        request.setToUserId(toUserId);
        request.setStatus(status);
        request.setMessage("");
        return request;
    }
}
