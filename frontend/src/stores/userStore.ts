import { defineStore } from 'pinia';
import { ref } from 'vue';
import type { UserState } from '@/types';

export const useUserStore = defineStore('user', () => {
  const playerId = ref<string | null>(null);
  const nickname = ref<string | null>(null);
  const roomId = ref<string | null>(null);
  const isHost = ref<boolean>(false);
  const isReady = ref<boolean>(false);
  const sessionId = ref<string | null>(null);

  function setUser(state: Partial<UserState>) {
    if (state.playerId !== undefined) playerId.value = state.playerId;
    if (state.nickname !== undefined) nickname.value = state.nickname;
    if (state.roomId !== undefined) roomId.value = state.roomId;
    if (state.isHost !== undefined) isHost.value = state.isHost;
    if (state.isReady !== undefined) isReady.value = state.isReady;
    if (state.sessionId !== undefined) sessionId.value = state.sessionId;
  }

  function reset() {
    playerId.value = null;
    nickname.value = null;
    roomId.value = null;
    isHost.value = false;
    isReady.value = false;
  }

  return {
    playerId,
    nickname,
    roomId,
    isHost,
    isReady,
    sessionId,
    setUser,
    reset
  };
});
