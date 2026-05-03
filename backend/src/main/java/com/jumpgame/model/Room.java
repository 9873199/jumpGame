package com.jumpgame.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Room {
    private String roomId;
    private String hostId;
    private String roomName;
    private int maxPlayers;
    private RoomStatus status;
    private List<Player> players;
    private LocalDateTime createTime;
    private LocalDateTime startTime;

    public enum RoomStatus {
        WAITING,
        COUNTDOWN,
        PLAYING,
        FINISHED
    }

    public Room(String roomId, String hostId, int maxPlayers) {
        this.roomId = roomId;
        this.hostId = hostId;
        this.roomName = "Room-" + roomId;
        this.maxPlayers = maxPlayers;
        this.status = RoomStatus.WAITING;
        this.players = new ArrayList<>();
        this.createTime = LocalDateTime.now();
    }

    public void addPlayer(Player player) {
        if (players == null) {
            players = new ArrayList<>();
        }
        players.add(player);
    }

    public void removePlayer(String playerId) {
        if (players != null) {
            players.removeIf(p -> p.getId().equals(playerId));
        }
    }

    public Player getPlayerById(String playerId) {
        if (players == null) return null;
        return players.stream()
                .filter(p -> p.getId().equals(playerId))
                .findFirst()
                .orElse(null);
    }

    public boolean allPlayersReady() {
        if (players == null || players.isEmpty()) return false;
        return players.stream().allMatch(Player::isReady);
    }

    public boolean allPlayersFinished() {
        if (players == null || players.isEmpty()) return false;
        return players.stream()
                .filter(p -> !p.isDisconnected())
                .allMatch(Player::isFinished);
    }

    public int getActivePlayerCount() {
        if (players == null) return 0;
        return (int) players.stream().filter(p -> !p.isDisconnected()).count();
    }

    public boolean isFull() {
        return getActivePlayerCount() >= maxPlayers;
    }
}
