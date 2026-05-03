package com.jumpgame.message;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class JoinRoomRequest {
    @NotBlank(message = "Room ID cannot be blank")
    private String roomId;
    
    @NotBlank(message = "Nickname cannot be blank")
    @Size(min = 1, max = 20, message = "Nickname must be between 1 and 20 characters")
    private String nickname;
}
