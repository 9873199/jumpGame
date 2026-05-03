import { defineStore } from 'pinia';
import { ref, computed } from 'vue';
import type { Player, RoomState, RoomStatus, ScoreUpdate, GameResult, RankedPlayer } from '@/types';

export const useRoomStore = defineStore('room', () => {
  const roomId = ref<string | null>(null);
  const hostId = ref<string | null>(null);
  const maxPlayers = ref<number>(8);
  const status = ref<RoomStatus>('WAITING');
  const players = ref<Player[]>([]);
  const scoreUpdates = ref<ScoreUpdate[]>([]);
  const gameResult = ref<GameResult | null>(null);

  const currentPlayers = computed(() => players.value.filter(p => !p.isDisconnected));
  const sortedPlayers = computed(() => {
    return [...currentPlayers.value].sort((a, b) => b.score - a.score);
  });

  const isHost = (playerId: string) => hostId.value === playerId;
  const allReady = computed(() => currentPlayers.value.every(p => p.isReady));

  function setRoomState(state: Partial<RoomState>) {
    if (state.roomId !== undefined) roomId.value = state.roomId;
    if (state.hostId !== undefined) hostId.value = state.hostId;
    if (state.maxPlayers !== undefined) maxPlayers.value = state.maxPlayers;
    if (state.status !== undefined) status.value = state.status;
    if (state.players !== undefined) players.value = state.players;
  }

  function updatePlayer(playerId: string, updates: Partial<Player>) {
    const player = players.value.find(p => p.id === playerId);
    if (player) {
      Object.assign(player, updates);
    }
  }

  function addScoreUpdate(update: ScoreUpdate) {
    scoreUpdates.value.push(update);
    const player = players.value.find(p => p.id === update.playerId);
    if (player) {
      player.score = update.score;
      player.combo = update.combo;
    }
  }

  function setGameResult(result: GameResult) {
    gameResult.value = result;
  }

  function reset() {
    roomId.value = null;
    hostId.value = null;
    maxPlayers.value = 8;
    status.value = 'WAITING';
    players.value = [];
    scoreUpdates.value = [];
    gameResult.value = null;
  }

  return {
    roomId,
    hostId,
    maxPlayers,
    status,
    players,
    scoreUpdates,
    gameResult,
    currentPlayers,
    sortedPlayers,
    isHost,
    allReady,
    setRoomState,
    updatePlayer,
    addScoreUpdate,
    setGameResult,
    reset
  };
});
