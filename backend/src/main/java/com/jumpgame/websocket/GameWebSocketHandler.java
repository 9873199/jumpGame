package com.jumpgame.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jumpgame.message.*;
import com.jumpgame.model.Player;
import com.jumpgame.model.Room;
import com.jumpgame.service.GameService;
import com.jumpgame.service.RoomService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Component
public class GameWebSocketHandler extends TextWebSocketHandler {

    private static final Logger logger = LoggerFactory.getLogger(GameWebSocketHandler.class);

    @Autowired
    private RoomService roomService;

    @Autowired
    private GameService gameService;

    @Autowired
    private ObjectMapper objectMapper;

    private final Map<String, WebSocketSession> sessions = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        logger.info("WebSocket connection established: {}", session.getId());
        sessions.put(session.getId(), session);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        try {
            String payload = message.getPayload();
            WebSocketMessage<?> wsMessage = objectMapper.readValue(payload, WebSocketMessage.class);
            
            switch (wsMessage.getType()) {
                case "heartbeat":
                    handleHeartbeat(session);
                    break;
                case "ready":
                    handleReady(session, payload);
                    break;
                case "start_game":
                    handleStartGame(session, payload);
                    break;
                case "score_update":
                    handleScoreUpdate(session, payload);
                    break;
                case "game_over":
                    handleGameOver(session, payload);
                    break;
                case "restart_game":
                    handleRestartGame(session, payload);
                    break;
                case "leave_room":
                    handleLeaveRoom(session, payload);
                    break;
                default:
                    logger.warn("Unknown message type: {}", wsMessage.getType());
            }
        } catch (Exception e) {
            logger.error("Error handling message: {}", e.getMessage(), e);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        logger.info("WebSocket connection closed: {}", session.getId());
        sessions.remove(session.getId());
        
        Player player = findPlayerBySessionId(session.getId());
        if (player != null) {
            roomService.markPlayerDisconnected(session.getId());
            
            Room room = roomService.getRoom(player.getRoomId());
            if (room != null) {
                broadcastRoomInfo(room);
                checkAndFinishGame(room);
            }
        }
    }

    private void handleHeartbeat(WebSocketSession session) {
        Player player = findPlayerBySessionId(session.getId());
        if (player != null) {
            player.setLastHeartbeat(LocalDateTime.now());
        }
    }

    private void handleReady(WebSocketSession session, String payload) throws IOException {
        ReadyMessage msg = objectMapper.readValue(payload, ReadyMessage.class);
        String playerId = msg.getPayload().getPlayerId();
        boolean isReady = msg.getPayload().isReady();
        
        Player player = roomService.getPlayer(playerId);
        if (player == null) {
            sendErrorMessage(session, "Invalid player");
            return;
        }

        Room room = roomService.getRoom(player.getRoomId());
        if (room == null || room.getStatus() != Room.RoomStatus.WAITING) {
            sendErrorMessage(session, "Cannot change ready state");
            return;
        }

        player.setSessionId(session.getId());
        roomService.updatePlayerReady(room.getRoomId(), playerId, isReady);
        broadcastRoomInfo(room);
    }

    private void handleStartGame(WebSocketSession session, String payload) throws IOException {
        StartGameMessage msg = objectMapper.readValue(payload, StartGameMessage.class);
        String playerId = msg.getPayload().getPlayerId();
        String roomId = msg.getPayload().getRoomId();

        if (!gameService.canStartGame(roomId, playerId)) {
            sendErrorMessage(session, "Cannot start game");
            return;
        }

        Player player = roomService.getPlayer(playerId);
        if (player == null) {
            sendErrorMessage(session, "Invalid player");
            return;
        }

        player.setSessionId(session.getId());

        Room room = roomService.getRoom(roomId);
        roomService.updateRoomStatus(roomId, Room.RoomStatus.COUNTDOWN);
        
        broadcastToRoom(room, createMessage("countdown", Map.of("seconds", 3)));
        
        scheduler.schedule(() -> {
            try {
                broadcastToRoom(room, createMessage("countdown", Map.of("seconds", 2)));
            } catch (IOException e) {
                logger.error("Error sending countdown: {}", e.getMessage());
            }
        }, 1, TimeUnit.SECONDS);
        
        scheduler.schedule(() -> {
            try {
                broadcastToRoom(room, createMessage("countdown", Map.of("seconds", 1)));
            } catch (IOException e) {
                logger.error("Error sending countdown: {}", e.getMessage());
            }
        }, 2, TimeUnit.SECONDS);
        
        scheduler.schedule(() -> {
            try {
                roomService.updateRoomStatus(roomId, Room.RoomStatus.PLAYING);
                broadcastToRoom(room, createMessage("game_start", Map.of("startTime", 
                        LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME))));
                broadcastRoomInfo(room);
            } catch (IOException e) {
                logger.error("Error starting game: {}", e.getMessage());
            }
        }, 3, TimeUnit.SECONDS);
    }

    private void handleScoreUpdate(WebSocketSession session, String payload) throws IOException {
        ScoreUpdateMessage msg = objectMapper.readValue(payload, ScoreUpdateMessage.class);
        ScoreUpdate scoreUpdate = msg.getPayload();
        
        Player player = roomService.getPlayer(scoreUpdate.getPlayerId());
        if (player == null) {
            sendErrorMessage(session, "Invalid player");
            return;
        }

        player.setSessionId(session.getId());

        Room room = roomService.getRoom(player.getRoomId());
        if (room == null || room.getStatus() != Room.RoomStatus.PLAYING) {
            sendErrorMessage(session, "Game not in progress");
            return;
        }

        if (!gameService.validateScoreUpdate(room.getRoomId(), player.getId(), scoreUpdate.getScore())) {
            sendErrorMessage(session, "Invalid score");
            return;
        }

        roomService.updatePlayerScore(room.getRoomId(), player.getId(), 
                scoreUpdate.getScore(), scoreUpdate.getCombo());

        ScoreUpdate broadcast = new ScoreUpdate(player.getId(), player.getNickname(),
                scoreUpdate.getScore(), scoreUpdate.getCombo());
        broadcastToRoom(room, createMessage("score_broadcast", broadcast));
    }

    private void handleGameOver(WebSocketSession session, String payload) throws IOException {
        GameOverMessage msg = objectMapper.readValue(payload, GameOverMessage.class);
        String playerId = msg.getPayload().getPlayerId();

        Player player = roomService.getPlayer(playerId);
        if (player == null) {
            sendErrorMessage(session, "Invalid player");
            return;
        }

        player.setSessionId(session.getId());

        Room room = roomService.getRoom(player.getRoomId());
        if (room == null) {
            return;
        }

        roomService.markPlayerFinished(room.getRoomId(), playerId);
        player.setFinished(true);

        broadcastToRoom(room, createMessage("player_finished", 
                Map.of("playerId", playerId, "nickname", player.getNickname(), "score", player.getScore())));

        checkAndFinishGame(room);
    }

    private void handleRestartGame(WebSocketSession session, String payload) throws IOException {
        RestartGameMessage msg = objectMapper.readValue(payload, RestartGameMessage.class);
        String playerId = msg.getPayload().getPlayerId();
        String roomId = msg.getPayload().getRoomId();

        if (!gameService.canRestartGame(roomId, playerId)) {
            sendErrorMessage(session, "Cannot restart game");
            return;
        }

        Player player = roomService.getPlayer(playerId);
        if (player == null) {
            sendErrorMessage(session, "Invalid player");
            return;
        }

        player.setSessionId(session.getId());

        roomService.resetRoomForNewGame(roomId);
        Room room = roomService.getRoom(roomId);
        
        broadcastToRoom(room, createMessage("game_restarted", Map.of()));
        broadcastRoomInfo(room);
    }

    private void handleLeaveRoom(WebSocketSession session, String payload) throws IOException {
        LeaveRoomMessage msg = objectMapper.readValue(payload, LeaveRoomMessage.class);
        String playerId = msg.getPayload().getPlayerId();
        String roomId = msg.getPayload().getRoomId();

        Player player = roomService.getPlayer(playerId);
        if (player == null) {
            sendErrorMessage(session, "Invalid player");
            return;
        }

        player.setSessionId(session.getId());

        Room room = roomService.getRoom(roomId);
        roomService.leaveRoom(roomId, playerId);

        if (room != null && room.getActivePlayerCount() > 0) {
            broadcastToRoom(room, createMessage("player_left", 
                    Map.of("playerId", playerId, "nickname", player.getNickname())));
            broadcastRoomInfo(room);
        }
    }

    private void checkAndFinishGame(Room room) throws IOException {
        if (room.allPlayersFinished()) {
            roomService.updateRoomStatus(room.getRoomId(), Room.RoomStatus.FINISHED);
            GameResult result = gameService.calculateFinalResult(room.getRoomId());
            broadcastToRoom(room, createMessage("game_finished", result));
        }
    }

    private void broadcastRoomInfo(Room room) throws IOException {
        RoomInfo roomInfo = convertToRoomInfo(room);
        broadcastToRoom(room, createMessage("room_update", roomInfo));
    }

    private void broadcastToRoom(Room room, WebSocketMessage<?> message) throws IOException {
        String json = objectMapper.writeValueAsString(message);
        TextMessage textMessage = new TextMessage(json);

        for (Player player : room.getPlayers()) {
            if (!player.isDisconnected()) {
                WebSocketSession session = sessions.get(player.getSessionId());
                if (session != null && session.isOpen()) {
                    try {
                        session.sendMessage(textMessage);
                    } catch (IOException e) {
                        logger.error("Error sending message to player {}: {}", player.getId(), e.getMessage());
                    }
                }
            }
        }
    }

    private void sendErrorMessage(WebSocketSession session, String message) throws IOException {
        WebSocketMessage<Map<String, String>> errorMsg = createMessage("error", Map.of("message", message));
        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(errorMsg)));
    }

    private <T> WebSocketMessage<T> createMessage(String type, T payload) {
        WebSocketMessage<T> msg = new WebSocketMessage<>();
        msg.setType(type);
        msg.setPayload(payload);
        msg.setTimestamp(LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        return msg;
    }

    private Player findPlayerBySessionId(String sessionId) {
        return roomService.getPlayerBySessionId(sessionId);
    }

    private RoomInfo convertToRoomInfo(Room room) {
        RoomInfo info = new RoomInfo();
        info.setRoomId(room.getRoomId());
        info.setHostId(room.getHostId());
        info.setMaxPlayers(room.getMaxPlayers());
        info.setStatus(room.getStatus().toString());

        Player host = room.getPlayerById(room.getHostId());
        if (host != null) {
            info.setHostNickname(host.getNickname());
        }

        java.util.List<RoomInfo.PlayerInfo> playerInfos = room.getPlayers().stream()
                .map(p -> {
                    RoomInfo.PlayerInfo pi = new RoomInfo.PlayerInfo();
                    pi.setId(p.getId());
                    pi.setNickname(p.getNickname());
                    pi.setHost(p.isHost());
                    pi.setReady(p.isReady());
                    pi.setFinished(p.isFinished());
                    pi.setDisconnected(p.isDisconnected());
                    pi.setScore(p.getScore());
                    pi.setCombo(p.getCombo());
                    return pi;
                })
                .toList();
        info.setPlayers(playerInfos);

        return info;
    }

    private static class ReadyMessage extends WebSocketMessage<ReadyPayload> {}
    private static class StartGameMessage extends WebSocketMessage<StartGamePayload> {}
    private static class ScoreUpdateMessage extends WebSocketMessage<ScoreUpdate> {}
    private static class GameOverMessage extends WebSocketMessage<GameOverPayload> {}
    private static class RestartGameMessage extends WebSocketMessage<RestartGamePayload> {}
    private static class LeaveRoomMessage extends WebSocketMessage<LeaveRoomPayload> {}

    private static class ReadyPayload {
        private String playerId;
        private boolean ready;
        public String getPlayerId() { return playerId; }
        public void setPlayerId(String playerId) { this.playerId = playerId; }
        public boolean isReady() { return ready; }
        public void setReady(boolean ready) { this.ready = ready; }
    }

    private static class StartGamePayload {
        private String playerId;
        private String roomId;
        public String getPlayerId() { return playerId; }
        public void setPlayerId(String playerId) { this.playerId = playerId; }
        public String getRoomId() { return roomId; }
        public void setRoomId(String roomId) { this.roomId = roomId; }
    }

    private static class GameOverPayload {
        private String playerId;
        public String getPlayerId() { return playerId; }
        public void setPlayerId(String playerId) { this.playerId = playerId; }
    }

    private static class RestartGamePayload {
        private String playerId;
        private String roomId;
        public String getPlayerId() { return playerId; }
        public void setPlayerId(String playerId) { this.playerId = playerId; }
        public String getRoomId() { return roomId; }
        public void setRoomId(String roomId) { this.roomId = roomId; }
    }

    private static class LeaveRoomPayload {
        private String playerId;
        private String roomId;
        public String getPlayerId() { return playerId; }
        public void setPlayerId(String playerId) { this.playerId = playerId; }
        public String getRoomId() { return roomId; }
        public void setRoomId(String roomId) { this.roomId = roomId; }
    }
}
