package com.edgechat.infra;

import com.edgechat.dto.SessionDto;
import java.time.Duration;

public interface SessionStore {
    void put(String token, SessionDto session, Duration ttl);
    SessionDto get(String token);
    void delete(String token);
}
