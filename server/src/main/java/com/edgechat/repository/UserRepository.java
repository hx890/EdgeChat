package com.edgechat.repository;

import com.edgechat.domain.User;
import java.util.List;
import java.util.Optional;

public interface UserRepository {
    Optional<User> findById(Long id);
    Optional<User> findByUsername(String username);
    List<User> findActiveUsersExclude(Long excludeUserId);
    boolean isActiveById(Long userId);
    User save(User user);
    void updatePassword(Long userId, String passwordHash, String passwordSalt);
    void bumpSessionVersion(Long userId);
    void updateProfile(Long userId, String displayName, String avatarKey);
    void softDelete(Long userId);
    void updateDisabled(Long userId, boolean isDisabled, String displayName, boolean bumpVersion);
    List<User> findAllNotDeleted();
}
