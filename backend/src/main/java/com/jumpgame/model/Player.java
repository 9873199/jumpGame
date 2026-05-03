package com.jumpgame.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Player {
    private String id;
    private String nickname;
    private String roomId;
    private boolean isHost;
    private boolean isReady;
    private boolean isFinished;
    private boolean isDisconnected;
    private int score;
    private int combo;
    private LocalDateTime joinTime;
    private LocalDateTime lastHeartbeat;
    private String sessionId;

    public Player(String id, String nickname, String roomId, boolean isHost, String sessionId) {
        this.id = id;
        this.nickname = nickname;
        this.roomId = roomId;
        this.isHost = isHost;
        this.isReady = false;
        this.isFinished = false;
        this.isDisconnected = false;
        this.score = 0;
        this.combo = 0;
        this.joinTime = LocalDateTime.now();
        this.lastHeartbeat = LocalDateTime.now();
        this.sessionId = sessionId;
    }

    public void resetForNewGame() {
        this.isReady = false;
        this.isFinished = false;
        this.score = 0;
        this.combo = 0;
    }
}
