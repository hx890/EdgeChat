package com.edgechat.infra;

import com.edgechat.dto.SessionDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Slf4j
@org.springframework.context.annotation.Profile("!redis")
public class InMemorySessionStore implements SessionStore {

    private final Map<String, Entry> store = new ConcurrentHashMap<>();

    @Override
    public void put(String token, SessionDto session, Duration ttl) {
        Duration effectiveTtl = ttl != null ? ttl : Duration.ofDays(7);
        store.put(token, new Entry(session, Instant.now().plus(effectiveTtl)));
    }

    @Override
    public SessionDto get(String token) {
        Entry entry = store.get(token);
        if (entry == null) return null;
        if (Instant.now().isAfter(entry.expiresAt)) {
            store.remove(token);
            return null;
        }
        return entry.session;
    }

    @Override
    public void delete(String token) {
        if (token != null) {
            store.remove(token);
        }
    }

    private record Entry(SessionDto session, Instant expiresAt) {}
}
