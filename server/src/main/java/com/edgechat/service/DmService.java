package com.edgechat.service;

import com.edgechat.dto.DmItemDto;
import com.edgechat.dto.request.OpenDmRequest;
import java.util.List;

public interface DmService {
    List<DmItemDto> listDms(Long userId);
    DmItemDto openDm(Long userId, OpenDmRequest request);
}
