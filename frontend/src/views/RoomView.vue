<template>
  <div class="container">
    <div class="card">
      <div class="room-header">
        <h2 class="room-title">房间: {{ roomStore.roomId }}</h2>
        <div class="room-status">
          状态: {{ getStatusText(roomStore.status) }}
        </div>
      </div>

      <div v-if="countdown > 0" class="countdown">
        <div class="countdown-number">{{ countdown }}</div>
        <div class="countdown-text">游戏即将开始</div>
      </div>

      <div class="player-list-section">
        <h3>玩家列表 ({{ roomStore.currentPlayers.length }}/{{ roomStore.maxPlayers }})</h3>
        <div class="player-list">
          <div 
            v-for="player in roomStore.currentPlayers" 
            :key="player.id"
            class="player-item"
            :class="{ 
              'is-me': player.id === userStore.playerId,
              'is-ready': player.isReady,
              'is-host': player.isHost 
            }"
          >
            <div class="player-info">
              <span class="player-name">{{ player.nickname }}</span>
              <span v-if="player.isHost" class="host-badge">房主</span>
              <span v-if="player.id === userStore.playerId" class="me-badge">我</span>
            </div>
            <div class="player-status">
              <span v-if="player.isReady" class="ready-badge">已准备</span>
              <span v-else class="not-ready-badge">未准备</span>
            </div>
          </div>
        </div>
      </div>

      <div class="action-section">
        <button 
          v-if="!isHost && !userStore.isReady && roomStore.status === 'WAITING'"
          class="btn btn-primary"
          @click="handleReady(true)"
        >
          准备
        </button>
        <button 
          v-if="!isHost && userStore.isReady && roomStore.status === 'WAITING'"
          class="btn btn-secondary"
          @click="handleReady(false)"
        >
          取消准备
        </button>

        <button 
          v-if="isHost && roomStore.status === 'WAITING'"
          class="btn btn-primary start-btn"
          @click="handleStartGame"
          :disabled="!canStart"
        >
          {{ canStart ? '开始游戏' : '等待所有玩家准备...' }}
        </button>

        <button 
          class="btn btn-secondary exit-btn"
          @click="handleLeaveRoom"
        >
          退出房间
        </button>
      </div>

      <div v-if="error" class="error">{{ error }}</div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useUserStore } from '@/stores/userStore';
import { useRoomStore } from '@/stores/roomStore';
import { webSocketService } from '@/services/websocket';
import { roomApi } from '@/services/api';
import type { WebSocketMessage, Player, RoomInfo } from '@/types';

const route = useRoute();
const router = useRouter();
const userStore = useUserStore();
const roomStore = useRoomStore();

const countdown = ref(0);
const error = ref('');

const isHost = computed(() => userStore.isHost);
const canStart = computed(() => {
  return roomStore.allReady && roomStore.currentPlayers.length >= 1;
});

const getStatusText = (status: string) => {
  const statusMap: Record<string, string> = {
    'WAITING': '等待中',
    'COUNTDOWN': '倒计时',
    'PLAYING': '游戏中',
    'FINISHED': '已结束'
  };
  return statusMap[status] || status;
};

const handleRoomUpdate = (message: WebSocketMessage) => {
  const roomData = message.payload as any;
  roomStore.setRoomState({
    roomId: roomData.roomId,
    hostId: roomData.hostId,
    maxPlayers: roomData.maxPlayers,
    status: roomData.status,
    players: roomData.players as Player[]
  });

  if (roomData.status === 'PLAYING') {
    router.push(`/game/${roomStore.roomId}`);
  }
};

const handleCountdown = (message: WebSocketMessage) => {
  const payload = message.payload as any;
  countdown.value = payload.seconds;
  roomStore.setRoomState({ status: 'COUNTDOWN' });
};

const handleGameStart = (message: WebSocketMessage) => {
  countdown.value = 0;
  roomStore.setRoomState({ status: 'PLAYING' });
  router.push(`/game/${roomStore.roomId}`);
};

const handleError = (message: WebSocketMessage) => {
  const payload = message.payload as any;
  error.value = payload.message || '发生错误';
};

const handleReady = (isReady: boolean) => {
  if (!userStore.playerId) return;
  webSocketService.sendReady(userStore.playerId, isReady);
  userStore.setUser({ isReady });
};

const handleStartGame = () => {
  if (!userStore.playerId || !roomStore.roomId) return;
  webSocketService.sendStartGame(userStore.playerId, roomStore.roomId);
};

const handleLeaveRoom = () => {
  if (userStore.playerId && roomStore.roomId) {
    webSocketService.sendLeaveRoom(userStore.playerId, roomStore.roomId);
  }
  userStore.reset();
  roomStore.reset();
  router.push('/');
};

onMounted(async () => {
  const roomId = route.params.roomId as string;
  
  if (!userStore.playerId) {
    router.push('/');
    return;
  }

  roomStore.setRoomState({ roomId });

  try {
    const roomInfo = await roomApi.getInfo(roomId);
    handleInitialRoomInfo(roomInfo);
  } catch (e) {
    console.error('Failed to load room info:', e);
    error.value = '无法加载房间信息';
  }

  try {
    const wsUrl = window.location.protocol === 'https:' 
      ? `wss://${window.location.host}/ws`
      : `ws://${window.location.host}/ws`;
    
    await webSocketService.connect(wsUrl);
    
    webSocketService.on('room_update', handleRoomUpdate);
    webSocketService.on('countdown', handleCountdown);
    webSocketService.on('game_start', handleGameStart);
    webSocketService.on('error', handleError);
  } catch (e) {
    console.error('Failed to connect WebSocket:', e);
    error.value = '连接服务器失败';
  }
});

const handleInitialRoomInfo = (roomData: any) => {
  roomStore.setRoomState({
    roomId: roomData.roomId,
    hostId: roomData.hostId,
    maxPlayers: roomData.maxPlayers,
    status: roomData.status,
    players: roomData.players as Player[]
  });
};

onUnmounted(() => {
  webSocketService.off('room_update', handleRoomUpdate);
  webSocketService.off('countdown', handleCountdown);
  webSocketService.off('game_start', handleGameStart);
  webSocketService.off('error', handleError);
});
</script>

<style scoped>
.room-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  padding-bottom: 15px;
  border-bottom: 1px solid #e0e0e0;
}

.room-title {
  color: #667eea;
  margin: 0;
}

.room-status {
  color: #666;
  font-size: 0.9rem;
}

.countdown {
  text-align: center;
  padding: 30px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 15px;
  margin-bottom: 20px;
}

.countdown-number {
  font-size: 5rem;
  font-weight: bold;
  color: white;
  animation: pulse 1s ease-in-out infinite;
}

.countdown-text {
  color: rgba(255, 255, 255, 0.8);
  font-size: 1.2rem;
  margin-top: 10px;
}

@keyframes pulse {
  0%, 100% { transform: scale(1); }
  50% { transform: scale(1.1); }
}

.player-list-section {
  margin-bottom: 20px;
}

.player-list-section h3 {
  margin-bottom: 15px;
  color: #333;
}

.player-list {
  max-height: 300px;
  overflow-y: auto;
}

.player-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 15px;
  background: #f8f9fa;
  border-radius: 10px;
  margin-bottom: 10px;
  border: 2px solid transparent;
  transition: all 0.3s;
}

.player-item.is-me {
  background: rgba(102, 126, 234, 0.1);
  border-color: #667eea;
}

.player-item.is-ready {
  background: rgba(39, 174, 96, 0.1);
}

.player-info {
  display: flex;
  align-items: center;
  gap: 10px;
}

.player-name {
  font-weight: 500;
  color: #333;
}

.host-badge {
  padding: 2px 8px;
  background: #f39c12;
  color: white;
  border-radius: 4px;
  font-size: 0.75rem;
}

.me-badge {
  padding: 2px 8px;
  background: #667eea;
  color: white;
  border-radius: 4px;
  font-size: 0.75rem;
}

.ready-badge {
  padding: 4px 12px;
  background: #27ae60;
  color: white;
  border-radius: 20px;
  font-size: 0.85rem;
}

.not-ready-badge {
  padding: 4px 12px;
  background: #95a5a6;
  color: white;
  border-radius: 20px;
  font-size: 0.85rem;
}

.action-section {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.start-btn {
  width: 100%;
}

.exit-btn {
  width: 100%;
}
</style>
