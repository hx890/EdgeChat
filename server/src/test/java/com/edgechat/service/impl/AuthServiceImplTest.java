package com.edgechat.service.impl;

import com.edgechat.ApiError;
import com.edgechat.config.EdgechatProperties;
import com.edgechat.domain.User;
import com.edgechat.dto.SessionDto;
import com.edgechat.dto.request.LoginRequest;
import com.edgechat.infra.SessionStore;
import com.edgechat.repository.UserRepository;
import com.edgechat.security.PasswordUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock private UserRepository userRepository;
    @Mock private SessionStore sessionStore;
    @Mock private EdgechatProperties properties;

    private AuthServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AuthServiceImpl(userRepository, sessionStore, properties);
    }

    @Test
    void loginReturnsSessionWhenPasswordIsCorrect() {
        var hash = PasswordUtil.hashPassword("admin123");
        User user = user(1L, "admin", "管理员");
        user.setPasswordHash(hash.hash());
        user.setPasswordSalt(hash.salt());
        user.setIsAdmin(true);
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(user));

        LoginRequest request = new LoginRequest();
        request.setUsername(" admin ");
        request.setPassword("admin123");

        SessionDto result = service.login(request);

        assertEquals(1L, result.getUserId());
        assertEquals("admin", result.getUsername());
        assertTrue(result.getIsAdmin());
        verify(sessionStore).put(eq(result.getToken()), any(SessionDto.class), any(Duration.class));
    }

    @Test
    void loginRejectsBlankCredentials() {
        LoginRequest request = new LoginRequest();
        request.setUsername("");
        request.setPassword("");

        ApiError error = assertThrows(ApiError.class, () -> service.login(request));

        assertEquals("请输入用户名和密码", error.getMessage());
    }

    @Test
    void loginRejectsWrongPassword() {
        var hash = PasswordUtil.hashPassword("right");
        User user = user(1L, "user1", "用户1");
        user.setPasswordHash(hash.hash());
        user.setPasswordSalt(hash.salt());
        when(userRepository.findByUsername("user1")).thenReturn(Optional.of(user));

        LoginRequest request = new LoginRequest();
        request.setUsername("user1");
        request.setPassword("wrong");

        ApiError error = assertThrows(ApiError.class, () -> service.login(request));

        assertEquals("账号或密码错误", error.getMessage());
        assertEquals(401, error.getStatus());
    }

    @Test
    void validateSessionDeletesSessionWhenVersionChanged() {
        SessionDto session = new SessionDto();
        session.setToken("token-1");
        session.setUserId(1L);
        session.setUsername("user1");
        session.setDisplayName("用户1");
        session.setIsAdmin(false);
        session.setSessionVersion(0);
        User user = user(1L, "user1", "用户1");
        user.setSessionVersion(1);

        when(sessionStore.get("token-1")).thenReturn(session);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        SessionDto result = service.validateSession("token-1");

        assertNull(result);
        verify(sessionStore).delete("token-1");
    }

    private User user(Long id, String username, String displayName) {
        User user = new User();
        user.setId(id);
        user.setUsername(username);
        user.setDisplayName(displayName);
        user.setIsDisabled(false);
        user.setIsAdmin(false);
        user.setSessionVersion(0);
        return user;
    }
}
