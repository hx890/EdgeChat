package com.edgechat.repository;

import com.edgechat.domain.Channel;
import java.util.List;
import java.util.Optional;

public interface ChannelRepository {
    Optional<Channel> findById(Long channelId);
    Optional<Channel> findByIdAndKind(Long channelId, String kind);
    Optional<Channel> findDmByDmKey(String dmKey);
    Channel save(Channel channel);
    void softDelete(Long channelId);
    List<Channel> findAccessibleChannels(Long userId);
    List<Channel> findDmsByUserId(Long userId);
    List<Channel> findAllPublicAndPrivate();
    List<Channel> findAllDms();
    void update(Long channelId, String name, String description, String avatarKey);
}
