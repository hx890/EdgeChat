package com.edgechat.repository;

import com.edgechat.domain.RegistrationInvite;
import java.util.List;
import java.util.Optional;

public interface RegistrationInviteRepository {
    Optional<RegistrationInvite> findByToken(String token);
    List<RegistrationInvite> findAll();
    RegistrationInvite save(RegistrationInvite invite);
    void markConsumed(Long inviteId, Long userId);
    void softDelete(Long inviteId);
}
