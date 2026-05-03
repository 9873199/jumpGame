package com.jumpgame.service;

import com.jumpgame.model.Player;
import com.jumpgame.model.Room;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
public class RoomService {

    @Value("${app.game.max-players-per-room:8}")
    private int defaultMaxPlayers;

    @Value("${app.game.reconnect-timeout-seconds:60}")
    private int reconnectTimeoutSeconds;

    private final Map<String, Room> rooms = new ConcurrentHashMap<>();
    private final Map<String, Player> players = new ConcurrentHashMap<>();
    private final Random random = new Random();

    public Room createRoom(String nickname, Integer maxPlayers, String sessionId) {
        String roomId = generateRoomId();
        String playerId = UUID.randomUUID().toString();
        
        int actualMaxPlayers = (maxPlayers != null && maxPlayers > 0 && maxPlayers <= 8) 
                ? maxPlayers : defaultMaxPlayers;
        
        Player host = new Player(playerId, nickname, roomId, true, sessionId);
        players.put(playerId, host);
        
        Room room = new Room(roomId, playerId, actualMaxPlayers);
        room.addPlayer(host);
        rooms.put(roomId, room);
        
        return room;
    }

    public Room joinRoom(String roomId, String nickname, String sessionId) {
        Room room = rooms.get(roomId);
        if (room == null) {
            throw new IllegalArgumentException("Room not found");
        }
        
        if (room.getStatus() != Room.RoomStatus.WAITING) {
            throw new IllegalStateException("Game already started or finished");
        }
        
        if (room.isFull()) {
            throw new IllegalStateException("Room is full");
        }
        
        String playerId = UUID.randomUUID().toString();
        Player player = new Player(playerId, nickname, roomId, false, sessionId);
        players.put(playerId, player);
        room.addPlayer(player);
        
        return room;
    }

    public void leaveRoom(String roomId, String playerId) {
        Room room = rooms.get(roomId);
        if (room == null) return;
        
        Player player = room.getPlayerById(playerId);
        if (player == null) return;
        
        if (player.isHost()) {
            Optional<Player> nextHost = room.getPlayers().stream()
                    .filter(p -> !p.getId().equals(playerId) && !p.isDisconnected())
                    .min(Comparator.comparing(Player::getJoinTime));
            
            if (nextHost.isPresent()) {
                nextHost.get().setHost(true);
                room.setHostId(nextHost.get().getId());
            } else {
                rooms.remove(roomId);
                return;
            }
        }
        
        room.removePlayer(playerId);
        players.remove(playerId);
        
        if (room.getActivePlayerCount() == 0) {
            rooms.remove(roomId);
        }
    }

    public void markPlayerDisconnected(String sessionId) {
        Player player = players.values().stream()
                .filter(p -> sessionId.equals(p.getSessionId()))
                .findFirst()
                .orElse(null);
        
        if (player != null) {
            player.setDisconnected(true);
            player.setLastHeartbeat(LocalDateTime.now());
        }
    }

    public Player reconnectPlayer(String sessionId, String newSessionId) {
        Player player = players.values().stream()
                .filter(p -> sessionId.equals(p.getSessionId()))
                .findFirst()
                .orElse(null);
        
        if (player != null && player.isDisconnected()) {
            player.setDisconnected(false);
            player.setSessionId(newSessionId);
            player.setLastHeartbeat(LocalDateTime.now());
            return player;
        }
        
        return null;
    }

    public Room getRoom(String roomId) {
        return rooms.get(roomId);
    }

    public Player getPlayer(String playerId) {
        return players.get(playerId);
    }

    public Player getPlayerBySessionId(String sessionId) {
        return players.values().stream()
                .filter(p -> sessionId.equals(p.getSessionId()))
                .findFirst()
                .orElse(null);
    }

    public List<Room> getAvailableRooms() {
        return rooms.values().stream()
                .filter(r -> r.getStatus() == Room.RoomStatus.WAITING)
                .filter(r -> !r.isFull())
                .collect(Collectors.toList());
    }

    public void updatePlayerReady(String roomId, String playerId, boolean isReady) {
        Room room = rooms.get(roomId);
        if (room == null) return;
        
        Player player = room.getPlayerById(playerId);
        if (player != null) {
            player.setReady(isReady);
        }
    }

    public void updatePlayerScore(String roomId, String playerId, int score, int combo) {
        Room room = rooms.get(roomId);
        if (room == null) return;
        
        Player player = room.getPlayerById(playerId);
        if (player != null && !player.isFinished()) {
            player.setScore(score);
            player.setCombo(combo);
        }
    }

    public void markPlayerFinished(String roomId, String playerId) {
        Room room = rooms.get(roomId);
        if (room == null) return;
        
        Player player = room.getPlayerById(playerId);
        if (player != null) {
            player.setFinished(true);
        }
    }

    public void updateRoomStatus(String roomId, Room.RoomStatus status) {
        Room room = rooms.get(roomId);
        if (room != null) {
            room.setStatus(status);
            if (status == Room.RoomStatus.PLAYING) {
                room.setStartTime(LocalDateTime.now());
            }
        }
    }

    public void resetRoomForNewGame(String roomId) {
        Room room = rooms.get(roomId);
        if (room == null) return;
        
        room.setStatus(Room.RoomStatus.WAITING);
        room.setStartTime(null);
        
        room.getPlayers().forEach(Player::resetForNewGame);
    }

    private String generateRoomId() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        String roomId;
        do {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 6; i++) {
                sb.append(chars.charAt(random.nextInt(chars.length())));
            }
            roomId = sb.toString();
        } while (rooms.containsKey(roomId));
        
        return roomId;
    }
}
