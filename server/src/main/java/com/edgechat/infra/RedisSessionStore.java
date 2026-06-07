package com.edgechat.infra;

import com.edgechat.dto.SessionDto;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
@org.springframework.context.annotation.Profile("redis")
public class RedisSessionStore implements SessionStore {

    private static final Duration SESSION_TTL = Duration.ofDays(7);

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    @Override
    public void put(String token, SessionDto session, Duration ttl) {
        try {
            String json = objectMapper.writeValueAsString(session);
            redisTemplate.opsForValue().set("session:" + token, json, ttl != null ? ttl : SESSION_TTL);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize session", e);
        }
    }

    @Override
    public SessionDto get(String token) {
        String json = redisTemplate.opsForValue().get("session:" + token);
        if (json == null) {
            return null;
        }
        try {
            SessionDto session = objectMapper.readValue(json, SessionDto.class);
            session.setToken(token);
            if (session.getSessionVersion() == null) {
                session.setSessionVersion(0);
            }
            if (session.getIsAdmin() == null) {
                session.setIsAdmin(false);
            }
            return session;
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to deserialize session", e);
        }
    }

    @Override
    public void delete(String token) {
        if (token != null) {
            redisTemplate.delete("session:" + token);
        }
    }
}
