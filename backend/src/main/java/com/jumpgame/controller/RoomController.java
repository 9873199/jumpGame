package com.jumpgame.controller;

import com.jumpgame.message.*;
import com.jumpgame.model.Player;
import com.jumpgame.model.Room;
import com.jumpgame.service.RoomService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class RoomController {

    @Autowired
    private RoomService roomService;

    @PostMapping("/rooms")
    public ResponseEntity<Map<String, Object>> createRoom(
            @Valid @RequestBody CreateRoomRequest request,
            @RequestHeader(value = "X-Session-Id", required = false) String sessionId) {
        
        if (sessionId == null || sessionId.isEmpty()) {
            sessionId = java.util.UUID.randomUUID().toString();
        }
        
        try {
            Room room = roomService.createRoom(request.getNickname(), request.getMaxPlayers(), sessionId);
            Player host = room.getPlayerById(room.getHostId());
            
            Map<String, Object> response = new HashMap<>();
            response.put("roomId", room.getRoomId());
            response.put("playerId", host.getId());
            response.put("nickname", host.getNickname());
            response.put("isHost", true);
            response.put("sessionId", sessionId);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/rooms/{roomId}/join")
    public ResponseEntity<Map<String, Object>> joinRoom(
            @PathVariable String roomId,
            @Valid @RequestBody JoinRoomRequest request,
            @RequestHeader(value = "X-Session-Id", required = false) String sessionId) {
        
        if (sessionId == null || sessionId.isEmpty()) {
            sessionId = java.util.UUID.randomUUID().toString();
        }
        
        try {
            Room room = roomService.joinRoom(roomId, request.getNickname(), sessionId);
            
            Player player = room.getPlayers().stream()
                    .filter(p -> request.getNickname().equals(p.getNickname()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Player not found"));
            
            Map<String, Object> response = new HashMap<>();
            response.put("roomId", room.getRoomId());
            response.put("playerId", player.getId());
            response.put("nickname", player.getNickname());
            response.put("isHost", player.isHost());
            response.put("sessionId", sessionId);
            
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/rooms")
    public ResponseEntity<List<Map<String, Object>>> getAvailableRooms() {
        List<Room> rooms = roomService.getAvailableRooms();
        
        List<Map<String, Object>> roomList = rooms.stream()
                .map(room -> {
                    Map<String, Object> info = new HashMap<>();
                    info.put("roomId", room.getRoomId());
                    info.put("roomName", room.getRoomName());
                    info.put("hostNickname", room.getPlayerById(room.getHostId()).getNickname());
                    info.put("currentPlayers", room.getActivePlayerCount());
                    info.put("maxPlayers", room.getMaxPlayers());
                    return info;
                })
                .collect(Collectors.toList());
        
        return ResponseEntity.ok(roomList);
    }

    @GetMapping("/rooms/{roomId}")
    public ResponseEntity<RoomInfo> getRoomInfo(@PathVariable String roomId) {
        Room room = roomService.getRoom(roomId);
        if (room == null) {
            return ResponseEntity.notFound().build();
        }
        
        RoomInfo info = convertToRoomInfo(room);
        return ResponseEntity.ok(info);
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

        List<RoomInfo.PlayerInfo> playerInfos = room.getPlayers().stream()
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
}
