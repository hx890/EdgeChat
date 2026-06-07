package com.edgechat.ws;

import com.edgechat.domain.Channel;
import com.edgechat.dto.MessageDto;
import com.edgechat.repository.ChannelMemberRepository;
import com.edgechat.repository.ChannelRepository;
import com.edgechat.service.MessageService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
@RequiredArgsConstructor
@Slf4j
public class ChatWebSocketHandler extends TextWebSocketHandler {

    private final ChannelRepository channelRepository;
    private final ChannelMemberRepository channelMemberRepository;
    private final MessageService messageService;
    private final ObjectMapper objectMapper;

    private final ConcurrentHashMap<String, CopyOnWriteArrayList<WebSocketSession>> roomConnections = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        var principal = session.getPrincipal();
        if (principal == null || !(principal instanceof UsernamePasswordAuthenticationToken authToken)) {
            session.close(CloseStatus.NOT_ACCEPTABLE);
            return;
        }
        if (!(authToken.getPrincipal() instanceof com.edgechat.security.AuthUser authUser)) {
            session.close(CloseStatus.NOT_ACCEPTABLE);
            return;
        }

        var uri = session.getUri();
        if (uri == null) {
            session.close(CloseStatus.BAD_DATA);
            return;
        }

        var pathSegments = uri.getPath().split("/");
        if (pathSegments.length < 5) {
            session.close(CloseStatus.BAD_DATA);
            return;
        }

        String kind = pathSegments[3];
        String idStr = pathSegments[4];
        Long roomId;
        try {
            roomId = Long.parseLong(idStr);
        } catch (NumberFormatException e) {
            session.close(CloseStatus.BAD_DATA);
            return;
        }

        var channel = channelRepository.findById(roomId);
        if (channel.isEmpty() || channel.get().getDeletedAt() != null) {
            sendError(session, "房间不存在");
            session.close(CloseStatus.NOT_ACCEPTABLE);
            return;
        }

        Channel ch = channel.get();
        if (!ch.getKind().toApiValue().equals(kind)) {
            sendError(session, "参数无效");
            session.close(CloseStatus.NOT_ACCEPTABLE);
            return;
        }

        if (ch.getKind() == Channel.ChannelKind.dm || ch.getKind() == Channel.ChannelKind.private_channel) {
            var membership = channelMemberRepository.findByChannelIdAndUserId(roomId, authUser.getUserId());
            if (membership.isEmpty() && !authUser.isAdmin()) {
                sendError(session, "无权访问该房间");
                session.close(CloseStatus.NOT_ACCEPTABLE);
                return;
            }
        }

        String roomKey = kind + ":" + roomId;
        session.getAttributes().put("roomKey", roomKey);
        session.getAttributes().put("userId", authUser.getUserId());
        session.getAttributes().put("roomId", roomId);
        session.getAttributes().put("kind", kind);

        roomConnections.computeIfAbsent(roomKey, k -> new CopyOnWriteArrayList<>()).add(session);

        var readyMsg = objectMapper.createObjectNode();
        readyMsg.put("type", "ready");
        var roomNode = readyMsg.putObject("room");
        roomNode.put("id", roomId);
        roomNode.put("kind", kind);
        roomNode.put("name", ch.getName());
        sendMessage(session, readyMsg.toString());

        log.debug("WebSocket connected: user={} room={}", authUser.getUserId(), roomKey);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String payload = message.getPayload();
        JsonNode node;
        try {
            node = objectMapper.readTree(payload);
        } catch (Exception e) {
            sendError(session, "无效的消息格式");
            return;
        }

        String type = node.has("type") ? node.get("type").asText() : "";
        if (!"send".equals(type)) {
            sendError(session, "未知的消息类型");
            return;
        }

        Long userId = (Long) session.getAttributes().get("userId");
        Long roomId = (Long) session.getAttributes().get("roomId");
        String roomKey = (String) session.getAttributes().get("roomKey");

        if (userId == null || roomId == null) {
            sendError(session, "未认证");
            return;
        }

        String content = node.has("content") ? node.get("content").asText() : "";
        Object attachment = node.has("attachment") && !node.get("attachment").isNull() ? node.get("attachment") : null;

        MessageDto msgDto = messageService.insertMessage(roomId, userId, content, attachment);

        var broadcastMsg = objectMapper.createObjectNode();
        broadcastMsg.put("type", "message");
        broadcastMsg.set("message", objectMapper.valueToTree(msgDto));

        broadcast(roomKey, broadcastMsg.toString());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        removeFromRoom(session);
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        log.debug("WebSocket transport error: {}", exception.getMessage());
        removeFromRoom(session);
    }

    private void removeFromRoom(WebSocketSession session) {
        String roomKey = (String) session.getAttributes().get("roomKey");
        if (roomKey != null) {
            var connections = roomConnections.get(roomKey);
            if (connections != null) {
                connections.remove(session);
                if (connections.isEmpty()) {
                    roomConnections.remove(roomKey);
                }
            }
        }
    }

    private void broadcast(String roomKey, String payload) {
        var connections = roomConnections.get(roomKey);
        if (connections == null) return;
        for (var s : connections) {
            if (s.isOpen()) {
                try {
                    s.sendMessage(new TextMessage(payload));
                } catch (IOException e) {
                    log.debug("Failed to broadcast to session: {}", e.getMessage());
                }
            }
        }
    }

    private void sendMessage(WebSocketSession session, String payload) {
        if (session.isOpen()) {
            try {
                session.sendMessage(new TextMessage(payload));
            } catch (IOException e) {
                log.debug("Failed to send message: {}", e.getMessage());
            }
        }
    }

    private void sendError(WebSocketSession session, String error) {
        var msg = objectMapper.createObjectNode();
        msg.put("type", "error");
        msg.put("error", error);
        sendMessage(session, msg.toString());
    }
}
