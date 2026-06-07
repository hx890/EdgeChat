package com.edgechat.repository;

import com.edgechat.domain.FriendRequest;
import java.util.List;
import java.util.Optional;

public interface FriendRequestRepository {
    FriendRequest save(FriendRequest request);
    Optional<FriendRequest> findById(Long id);
    Optional<FriendRequest> findPendingBetween(Long fromUserId, Long toUserId);
    boolean areFriends(Long userId1, Long userId2);
    List<FriendRequest> findIncoming(Long userId);
    List<FriendRequest> findOutgoing(Long userId);
    List<FriendRequest> findFriends(Long userId);
    void updateStatus(Long id, String status);
    void deleteFriendship(Long userId1, Long userId2);
}
