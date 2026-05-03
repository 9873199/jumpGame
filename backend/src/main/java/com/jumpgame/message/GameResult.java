package com.jumpgame.message;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GameResult {
    private String roomId;
    private List<RankedPlayer> rankings;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RankedPlayer {
        private String playerId;
        private String nickname;
        private int rank;
        private int score;
        private boolean isDisconnected;
    }
}
