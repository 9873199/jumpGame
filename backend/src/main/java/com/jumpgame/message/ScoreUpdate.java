package com.jumpgame.message;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ScoreUpdate {
    private String playerId;
    private String nickname;
    private int score;
    private int combo;
}
