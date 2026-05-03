<template>
  <div class="game-container">
    <div v-if="!gameStarted && countdown > 0" class="countdown-overlay">
      <div class="countdown-number">{{ countdown }}</div>
      <div class="countdown-text">准备开始...</div>
    </div>

    <div class="game-area">
      <canvas 
        ref="canvasRef"
        :width="canvasWidth"
        :height="canvasHeight"
        @mousedown="handleMouseDown"
        @mouseup="handleMouseUp"
        @touchstart="handleTouchStart"
        @touchend="handleTouchEnd"
      ></canvas>
    </div>

    <div class="leaderboard">
      <h3>实时排行榜</h3>
      <div class="player-ranks">
        <div 
          v-for="(player, index) in sortedPlayers" 
          :key="player.id"
          class="rank-item"
          :class="{ 
            'is-me': player.id === userStore.playerId,
            'is-finished': player.isFinished,
            'rank-1': index === 0,
            'rank-2': index === 1,
            'rank-3': index === 2
          }"
        >
          <div class="rank-number">
            <span v-if="index === 0" class="medal gold">🥇</span>
            <span v-else-if="index === 1" class="medal silver">🥈</span>
            <span v-else-if="index === 2" class="medal bronze">🥉</span>
            <span v-else>{{ index + 1 }}</span>
          </div>
          <div class="rank-info">
            <div class="rank-name">
              {{ player.nickname }}
              <span v-if="player.id === userStore.playerId" class="me-badge">我</span>
              <span v-if="player.isFinished" class="finished-badge">已完成</span>
            </div>
            <div class="rank-score">
              分数: {{ player.score }}
              <span v-if="player.combo > 0" class="combo-text">{{ player.combo }}x连击</span>
            </div>
          </div>
        </div>
      </div>
    </div>

    <div v-if="showResult" class="result-overlay">
      <div class="result-card">
        <h2 class="result-title">比赛结束!</h2>
        
        <div class="podium">
          <div v-if="rankings[1]" class="podium-step step-2">
            <div class="podium-name">{{ rankings[1].nickname }}</div>
            <div class="podium-score">{{ rankings[1].score }}分</div>
            <div class="podium-rank">2</div>
          </div>
          
          <div v-if="rankings[0]" class="podium-step step-1">
            <div class="crown">👑</div>
            <div class="podium-name">{{ rankings[0].nickname }}</div>
            <div class="podium-score">{{ rankings[0].score }}分</div>
            <div class="podium-rank">1</div>
          </div>
          
          <div v-if="rankings[2]" class="podium-step step-3">
            <div class="podium-name">{{ rankings[2].nickname }}</div>
            <div class="podium-score">{{ rankings[2].score }}分</div>
            <div class="podium-rank">3</div>
          </div>
        </div>

        <div v-if="rankings.length > 3" class="other-ranks">
          <h4>其他排名</h4>
          <div 
            v-for="(player, index) in rankings.slice(3)" 
            :key="player.playerId"
            class="other-rank-item"
          >
            <span class="other-rank-num">{{ index + 4 }}.</span>
            <span class="other-rank-name">{{ player.nickname }}</span>
            <span class="other-rank-score">{{ player.score }}分</span>
          </div>
        </div>

        <div class="result-actions">
          <button 
            v-if="isHost"
            class="btn btn-primary"
            @click="handleRestartGame"
          >
            重新开始
          </button>
          <button 
            class="btn btn-secondary"
            @click="handleLeaveGame"
          >
            返回大厅
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useUserStore } from '@/stores/userStore';
import { useRoomStore } from '@/stores/roomStore';
import { webSocketService } from '@/services/websocket';
import { JumpGame } from '@/game/JumpGame';
import type { WebSocketMessage, ScoreUpdate, GameResult, RankedPlayer } from '@/types';

const route = useRoute();
const router = useRouter();
const userStore = useUserStore();
const roomStore = useRoomStore();

const canvasRef = ref<HTMLCanvasElement | null>(null);
const canvasWidth = ref(800);
const canvasHeight = ref(600);

const game = ref<JumpGame | null>(null);
const gameStarted = ref(false);
const countdown = ref(0);
const showResult = ref(false);
const isHost = computed(() => userStore.isHost);
const sortedPlayers = computed(() => roomStore.sortedPlayers);
const rankings = ref<RankedPlayer[]>([]);

const handleMouseDown = () => {
  if (game.value && gameStarted.value) {
    game.value.startCharging();
  }
};

const handleMouseUp = () => {
  if (game.value && gameStarted.value) {
    game.value.release();
  }
};

const handleTouchStart = (e: TouchEvent) => {
  e.preventDefault();
  handleMouseDown();
};

const handleTouchEnd = (e: TouchEvent) => {
  e.preventDefault();
  handleMouseUp();
};

const handleScoreUpdate = (score: number, combo: number) => {
  if (userStore.playerId && userStore.nickname) {
    webSocketService.sendScoreUpdate(
      userStore.playerId,
      userStore.nickname,
      score,
      combo
    );
  }
};

const handleGameOver = (score: number) => {
  if (userStore.playerId) {
    webSocketService.sendGameOver(userStore.playerId);
  }
};

const handleScoreBroadcast = (message: WebSocketMessage) => {
  const update = message.payload as ScoreUpdate;
  roomStore.addScoreUpdate(update);
};

const handlePlayerFinished = (message: WebSocketMessage) => {
  const payload = message.payload as any;
  roomStore.updatePlayer(payload.playerId, { isFinished: true, score: payload.score });
};

const handleGameFinished = (message: WebSocketMessage) => {
  const result = message.payload as GameResult;
  roomStore.setGameResult(result);
  rankings.value = result.rankings;
  showResult.value = true;
  gameStarted.value = false;
  
  if (game.value) {
    game.value.stop();
  }
};

const handleCountdown = (message: WebSocketMessage) => {
  const payload = message.payload as any;
  countdown.value = payload.seconds;
};

const handleGameStart = () => {
  countdown.value = 0;
  gameStarted.value = true;
  showResult.value = false;
  
  if (game.value) {
    game.value.start();
  }
};

const handleRestartGame = () => {
  if (userStore.playerId && roomStore.roomId) {
    webSocketService.sendRestartGame(userStore.playerId, roomStore.roomId);
  }
};

const handleLeaveGame = () => {
  if (game.value) {
    game.value.stop();
  }
  webSocketService.disconnect();
  userStore.reset();
  roomStore.reset();
  router.push('/');
};

const handleGameRestarted = () => {
  showResult.value = false;
  countdown.value = 3;
  gameStarted.value = false;
  roomStore.reset();
  
  router.push(`/room/${roomStore.roomId}`);
};

const handleError = (message: WebSocketMessage) => {
  console.error('WebSocket error:', message);
};

onMounted(() => {
  if (!userStore.playerId) {
    router.push('/');
    return;
  }

  const updateCanvasSize = () => {
    const maxWidth = Math.min(window.innerWidth - 320, 800);
    const maxHeight = Math.min(window.innerHeight - 40, 600);
    canvasWidth.value = Math.max(400, maxWidth);
    canvasHeight.value = Math.max(300, maxHeight);
  };

  updateCanvasSize();
  window.addEventListener('resize', updateCanvasSize);

  if (canvasRef.value) {
    game.value = new JumpGame(canvasRef.value);
    game.value.setOnScoreUpdate(handleScoreUpdate);
    game.value.setOnGameOver(handleGameOver);
  }

  webSocketService.on('countdown', handleCountdown);
  webSocketService.on('game_start', handleGameStart);
  webSocketService.on('score_broadcast', handleScoreBroadcast);
  webSocketService.on('player_finished', handlePlayerFinished);
  webSocketService.on('game_finished', handleGameFinished);
  webSocketService.on('game_restarted', handleGameRestarted);
  webSocketService.on('error', handleError);

  countdown.value = 3;
  setTimeout(() => {
    gameStarted.value = true;
    countdown.value = 0;
    if (game.value) {
      game.value.start();
    }
  }, 100);
});

onUnmounted(() => {
  if (game.value) {
    game.value.stop();
  }
  
  webSocketService.off('countdown', handleCountdown);
  webSocketService.off('game_start', handleGameStart);
  webSocketService.off('score_broadcast', handleScoreBroadcast);
  webSocketService.off('player_finished', handlePlayerFinished);
  webSocketService.off('game_finished', handleGameFinished);
  webSocketService.off('game_restarted', handleGameRestarted);
  webSocketService.off('error', handleError);
});
</script>

<style scoped>
.game-container {
  width: 100%;
  height: 100%;
  display: flex;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  padding: 20px;
  box-sizing: border-box;
}

.game-area {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
}

canvas {
  border-radius: 15px;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.3);
  touch-action: none;
}

.leaderboard {
  width: 300px;
  margin-left: 20px;
  background: rgba(255, 255, 255, 0.95);
  border-radius: 15px;
  padding: 20px;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.2);
  overflow-y: auto;
  max-height: calc(100vh - 40px);
}

.leaderboard h3 {
  margin: 0 0 15px 0;
  color: #667eea;
  text-align: center;
}

.player-ranks {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.rank-item {
  display: flex;
  align-items: center;
  padding: 12px;
  background: #f8f9fa;
  border-radius: 10px;
  border: 2px solid transparent;
  transition: all 0.3s;
}

.rank-item.is-me {
  background: rgba(102, 126, 234, 0.1);
  border-color: #667eea;
}

.rank-item.is-finished {
  opacity: 0.7;
}

.rank-item.rank-1 {
  background: linear-gradient(135deg, #FFD700 0%, #FFA500 100%);
  color: white;
}

.rank-item.rank-2 {
  background: linear-gradient(135deg, #C0C0C0 0%, #A8A8A8 100%);
  color: white;
}

.rank-item.rank-3 {
  background: linear-gradient(135deg, #CD7F32 0%, #B87333 100%);
  color: white;
}

.rank-number {
  width: 40px;
  font-size: 1.5rem;
  font-weight: bold;
  text-align: center;
}

.medal {
  font-size: 1.8rem;
}

.rank-info {
  flex: 1;
  margin-left: 10px;
}

.rank-name {
  font-weight: 600;
  font-size: 0.95rem;
}

.me-badge {
  padding: 2px 6px;
  background: #667eea;
  color: white;
  border-radius: 4px;
  font-size: 0.7rem;
  margin-left: 5px;
}

.finished-badge {
  padding: 2px 6px;
  background: #27ae60;
  color: white;
  border-radius: 4px;
  font-size: 0.7rem;
  margin-left: 5px;
}

.rank-score {
  font-size: 0.85rem;
  color: #666;
  margin-top: 4px;
}

.combo-text {
  color: #FF6B6B;
  font-weight: 600;
  margin-left: 8px;
}

.countdown-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.7);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  z-index: 100;
}

.countdown-number {
  font-size: 8rem;
  font-weight: bold;
  color: white;
  animation: pulse 1s ease-in-out infinite;
}

.countdown-text {
  font-size: 1.5rem;
  color: rgba(255, 255, 255, 0.8);
  margin-top: 20px;
}

@keyframes pulse {
  0%, 100% { transform: scale(1); }
  50% { transform: scale(1.1); }
}

.result-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.8);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 100;
}

.result-card {
  background: white;
  border-radius: 20px;
  padding: 40px;
  max-width: 600px;
  width: 90%;
  text-align: center;
}

.result-title {
  color: #667eea;
  font-size: 2rem;
  margin: 0 0 30px 0;
}

.podium {
  display: flex;
  align-items: flex-end;
  justify-content: center;
  margin-bottom: 30px;
  height: 200px;
}

.podium-step {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: flex-end;
  border-radius: 10px 10px 0 0;
  margin: 0 10px;
  padding: 10px;
  min-width: 100px;
}

.podium-step.step-1 {
  height: 150px;
  background: linear-gradient(135deg, #FFD700 0%, #FFA500 100%);
  color: white;
}

.podium-step.step-2 {
  height: 120px;
  background: linear-gradient(135deg, #C0C0C0 0%, #A8A8A8 100%);
  color: white;
}

.podium-step.step-3 {
  height: 100px;
  background: linear-gradient(135deg, #CD7F32 0%, #B87333 100%);
  color: white;
}

.crown {
  font-size: 2rem;
  margin-bottom: 5px;
}

.podium-name {
  font-weight: bold;
  font-size: 0.9rem;
  margin-bottom: 5px;
}

.podium-score {
  font-size: 0.8rem;
  opacity: 0.9;
}

.podium-rank {
  font-size: 2.5rem;
  font-weight: bold;
  margin-top: 10px;
}

.other-ranks {
  margin-top: 20px;
  padding-top: 20px;
  border-top: 1px solid #e0e0e0;
}

.other-ranks h4 {
  color: #666;
  margin: 0 0 10px 0;
}

.other-rank-item {
  display: flex;
  align-items: center;
  padding: 8px 0;
  border-bottom: 1px solid #f0f0f0;
}

.other-rank-num {
  width: 30px;
  color: #999;
}

.other-rank-name {
  flex: 1;
  text-align: left;
  color: #333;
}

.other-rank-score {
  color: #667eea;
  font-weight: 600;
}

.result-actions {
  display: flex;
  gap: 15px;
  justify-content: center;
  margin-top: 30px;
}
</style>
