<template>
  <div class="container">
    <div class="card">
      <h1 class="title">跳一跳</h1>
      <p class="subtitle">多人竞技游戏</p>

      <div class="form-section">
        <div class="form-group">
          <label>你的昵称</label>
          <input 
            v-model="nickname" 
            type="text" 
            placeholder="请输入昵称" 
            maxlength="20"
          />
        </div>

        <div class="divider"><span>创建房间</span></div>

        <div class="form-group">
          <label>房间最大人数 (可选，默认8人)</label>
          <input 
            v-model.number="maxPlayers" 
            type="number" 
            min="2" 
            max="8"
          />
        </div>

        <button 
          class="btn btn-primary create-btn" 
          @click="createRoom"
          :disabled="!nickname || creating"
        >
          {{ creating ? '创建中...' : '创建房间' }}
        </button>

        <div class="divider"><span>加入房间</span></div>

        <div class="form-group">
          <label>房间号</label>
          <input 
            v-model="joinRoomId" 
            type="text" 
            placeholder="请输入房间号" 
            maxlength="6"
          />
        </div>

        <button 
          class="btn btn-secondary join-btn" 
          @click="joinRoom"
          :disabled="!nickname || !joinRoomId || joining"
        >
          {{ joining ? '加入中...' : '加入房间' }}
        </button>

        <div v-if="error" class="error">{{ error }}</div>
      </div>

      <div v-if="roomList.length > 0" class="room-list-section">
        <h3>可用房间</h3>
        <div class="room-list">
          <div 
            v-for="room in roomList" 
            :key="room.roomId" 
            class="room-item"
            @click="selectRoom(room.roomId)"
          >
            <div class="room-info">
              <div class="room-name">{{ room.roomName }} ({{ room.roomId }})</div>
              <div class="room-host">房主: {{ room.hostNickname }}</div>
            </div>
            <div class="room-players">{{ room.currentPlayers }}/{{ room.maxPlayers }}</div>
            <button 
              class="btn btn-primary btn-sm"
              :disabled="!nickname || room.currentPlayers >= room.maxPlayers"
            >
              加入
            </button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { roomApi } from '@/services/api';
import { useUserStore } from '@/stores/userStore';
import { useRoomStore } from '@/stores/roomStore';
import type { RoomListItem } from '@/services/api';

const router = useRouter();
const userStore = useUserStore();
const roomStore = useRoomStore();

const nickname = ref('');
const maxPlayers = ref<number | undefined>(undefined);
const joinRoomId = ref('');
const creating = ref(false);
const joining = ref(false);
const error = ref('');
const roomList = ref<RoomListItem[]>([]);

onMounted(async () => {
  await loadRoomList();
});

const loadRoomList = async () => {
  try {
    roomList.value = await roomApi.getList();
  } catch (e) {
    console.error('Failed to load room list:', e);
  }
};

const createRoom = async () => {
  if (!nickname.value.trim()) {
    error.value = '请输入昵称';
    return;
  }

  creating.value = true;
  error.value = '';

  try {
    const response = await roomApi.create({
      nickname: nickname.value.trim(),
      maxPlayers: maxPlayers.value
    });

    userStore.setUser({
      playerId: response.playerId,
      nickname: response.nickname,
      roomId: response.roomId,
      isHost: response.isHost,
      sessionId: response.sessionId
    });

    roomStore.setRoomState({
      roomId: response.roomId
    });

    router.push(`/room/${response.roomId}`);
  } catch (e: any) {
    error.value = e.response?.data?.error || '创建房间失败';
  } finally {
    creating.value = false;
  }
};

const joinRoom = async () => {
  if (!nickname.value.trim()) {
    error.value = '请输入昵称';
    return;
  }

  if (!joinRoomId.value.trim()) {
    error.value = '请输入房间号';
    return;
  }

  joining.value = true;
  error.value = '';

  try {
    const response = await roomApi.join(
      joinRoomId.value.trim().toUpperCase(),
      nickname.value.trim()
    );

    userStore.setUser({
      playerId: response.playerId,
      nickname: response.nickname,
      roomId: response.roomId,
      isHost: response.isHost,
      sessionId: response.sessionId
    });

    roomStore.setRoomState({
      roomId: response.roomId
    });

    router.push(`/room/${response.roomId}`);
  } catch (e: any) {
    if (e.response?.status === 404) {
      error.value = '房间不存在';
    } else {
      error.value = e.response?.data?.error || '加入房间失败';
    }
  } finally {
    joining.value = false;
  }
};

const selectRoom = (roomId: string) => {
  joinRoomId.value = roomId;
};
</script>

<style scoped>
.subtitle {
  text-align: center;
  color: #666;
  margin-bottom: 30px;
}

.form-section {
  margin-bottom: 30px;
}

.create-btn, .join-btn {
  width: 100%;
  margin-bottom: 10px;
}

.btn-sm {
  padding: 8px 16px;
  font-size: 0.85rem;
}

.room-list-section {
  border-top: 1px solid #e0e0e0;
  padding-top: 20px;
}

.room-list-section h3 {
  margin-bottom: 15px;
  color: #333;
}

.room-item {
  cursor: pointer;
}

.room-item:hover {
  background: #f0f0f0;
}
</style>
