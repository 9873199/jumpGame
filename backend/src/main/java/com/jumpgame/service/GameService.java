package com.jumpgame.service;

import com.jumpgame.message.GameResult;
import com.jumpgame.model.Player;
import com.jumpgame.model.Room;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class GameService {

    @Autowired
    private RoomService roomService;

    @Autowired
    private AntiCheatService antiCheatService;

    @Value("${app.game.max-score-increment:150}")
    private int maxScoreIncrement;

    public GameResult calculateFinalResult(String roomId) {
        Room room = roomService.getRoom(roomId);
        if (room == null) {
            throw new IllegalArgumentException("Room not found");
        }

        List<Player> sortedPlayers = room.getPlayers().stream()
                .sorted(Comparator.comparingInt(Player::getScore).reversed()
                        .thenComparing(Player::getJoinTime))
                .collect(Collectors.toList());

        List<GameResult.RankedPlayer> rankings = new ArrayList<>();
        int rank = 1;
        int previousScore = -1;
        int playersWithSameScore = 0;

        for (int i = 0; i < sortedPlayers.size(); i++) {
            Player player = sortedPlayers.get(i);
            
            if (player.getScore() != previousScore) {
                rank = i + 1;
                playersWithSameScore = 1;
            } else {
                playersWithSameScore++;
            }
            previousScore = player.getScore();

            GameResult.RankedPlayer rankedPlayer = new GameResult.RankedPlayer();
            rankedPlayer.setPlayerId(player.getId());
            rankedPlayer.setNickname(player.getNickname());
            rankedPlayer.setRank(rank);
            rankedPlayer.setScore(player.getScore());
            rankedPlayer.setDisconnected(player.isDisconnected());

            rankings.add(rankedPlayer);
        }

        GameResult result = new GameResult();
        result.setRoomId(roomId);
        result.setRankings(rankings);

        return result;
    }

    public boolean validateScoreUpdate(String roomId, String playerId, int newScore) {
        Room room = roomService.getRoom(roomId);
        if (room == null) {
            return false;
        }

        Player player = room.getPlayerById(playerId);
        if (player == null) {
            return false;
        }

        if (player.isFinished()) {
            return false;
        }

        return antiCheatService.validateScore(player.getScore(), newScore, maxScoreIncrement);
    }

    public boolean canStartGame(String roomId, String playerId) {
        Room room = roomService.getRoom(roomId);
        if (room == null) {
            return false;
        }

        if (!playerId.equals(room.getHostId())) {
            return false;
        }

        if (room.getStatus() != Room.RoomStatus.WAITING) {
            return false;
        }

        if (room.getActivePlayerCount() < 1) {
            return false;
        }

        return room.allPlayersReady();
    }

    public boolean canRestartGame(String roomId, String playerId) {
        Room room = roomService.getRoom(roomId);
        if (room == null) {
            return false;
        }

        if (!playerId.equals(room.getHostId())) {
            return false;
        }

        Room.RoomStatus status = room.getStatus();
        return status == Room.RoomStatus.FINISHED;
    }
}
