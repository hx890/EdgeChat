package com.edgechat.service;

import com.edgechat.dto.SessionDto;
import com.edgechat.dto.request.ChangePasswordRequest;
import com.edgechat.dto.request.LoginRequest;

public interface AuthService {
    SessionDto login(LoginRequest request);
    SessionDto getSession(String token);
    void logout(String token);
    void changePassword(Long userId, ChangePasswordRequest request);
    SessionDto validateSession(String token);
    SessionDto refreshSession(SessionDto session);
}
