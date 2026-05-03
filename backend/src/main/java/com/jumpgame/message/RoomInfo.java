package com.jumpgame.message;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RoomInfo {
    private String roomId;
    private String hostId;
    private String hostNickname;
    private int maxPlayers;
    private String status;
    private List<PlayerInfo> players;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PlayerInfo {
        private String id;
        private String nickname;
        private boolean isHost;
        private boolean isReady;
        private boolean isFinished;
        private boolean isDisconnected;
        private int score;
        private int combo;
    }
}
