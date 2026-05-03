import axios from 'axios';

const api = axios.create({
  baseURL: '/api',
  timeout: 10000,
  headers: {
    'Content-Type': 'application/json'
  }
});

export interface CreateRoomRequest {
  nickname: string;
  maxPlayers?: number;
}

export interface JoinRoomRequest {
  roomId: string;
  nickname: string;
}

export interface RoomResponse {
  roomId: string;
  playerId: string;
  nickname: string;
  isHost: boolean;
  sessionId: string;
}

export interface RoomListItem {
  roomId: string;
  roomName: string;
  hostNickname: string;
  currentPlayers: number;
  maxPlayers: number;
}

export const roomApi = {
  create: async (request: CreateRoomRequest, sessionId?: string): Promise<RoomResponse> => {
    const headers = sessionId ? { 'X-Session-Id': sessionId } : {};
    const response = await api.post('/rooms', request, { headers });
    return response.data;
  },

  join: async (roomId: string, nickname: string, sessionId?: string): Promise<RoomResponse> => {
    const headers = sessionId ? { 'X-Session-Id': sessionId } : {};
    const response = await api.post(`/rooms/${roomId}/join`, { roomId, nickname }, { headers });
    return response.data;
  },

  getList: async (): Promise<RoomListItem[]> => {
    const response = await api.get('/rooms');
    return response.data;
  },

  getInfo: async (roomId: string) => {
    const response = await api.get(`/rooms/${roomId}`);
    return response.data;
  }
};

export default api;
