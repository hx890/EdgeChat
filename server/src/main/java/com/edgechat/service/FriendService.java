package com.edgechat.service;

import com.edgechat.dto.FriendRequestDto;
import java.util.List;

public interface FriendService {
    FriendRequestDto sendRequest(Long fromUserId, String toUsername, String message);
    FriendRequestDto acceptRequest(Long requestId, Long userId);
    FriendRequestDto rejectRequest(Long requestId, Long userId);
    List<FriendRequestDto> listIncoming(Long userId);
    List<FriendRequestDto> listOutgoing(Long userId);
    List<FriendRequestDto> listFriends(Long userId);
    boolean areFriends(Long userId1, Long userId2);
    void deleteFriend(Long userId, Long friendUserId);
}
