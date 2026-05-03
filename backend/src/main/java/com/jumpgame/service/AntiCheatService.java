package com.jumpgame.service;

import org.springframework.stereotype.Service;

@Service
public class AntiCheatService {

    public boolean validateScore(int previousScore, int newScore, int maxIncrement) {
        if (newScore < previousScore) {
            return false;
        }

        if (newScore == previousScore) {
            return true;
        }

        int increment = newScore - previousScore;
        
        if (increment > maxIncrement) {
            return false;
        }

        return true;
    }

    public boolean validateScoreIncrement(int previousScore, int newScore, int maxIncrement) {
        return validateScore(previousScore, newScore, maxIncrement);
    }
}
