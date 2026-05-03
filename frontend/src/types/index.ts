export interface Player {
  id: string;
  nickname: string;
  isHost: boolean;
  isReady: boolean;
  isFinished: boolean;
  isDisconnected: boolean;
  score: number;
  combo: number;
}

export interface Room {
  roomId: string;
  hostId: string;
  hostNickname: string;
  maxPlayers: number;
  status: RoomStatus;
  players: Player[];
}

export type RoomStatus = 'WAITING' | 'COUNTDOWN' | 'PLAYING' | 'FINISHED';

export interface GameResult {
  roomId: string;
  rankings: RankedPlayer[];
}

export interface RankedPlayer {
  playerId: string;
  nickname: string;
  rank: number;
  score: number;
  isDisconnected: boolean;
}

export interface ScoreUpdate {
  playerId: string;
  nickname: string;
  score: number;
  combo: number;
}

export interface WebSocketMessage<T = unknown> {
  type: string;
  payload: T;
  timestamp: string;
}

export interface UserState {
  playerId: string | null;
  nickname: string | null;
  roomId: string | null;
  isHost: boolean;
  isReady: boolean;
  sessionId: string | null;
}

export interface RoomState {
  roomId: string | null;
  hostId: string | null;
  maxPlayers: number;
  status: RoomStatus;
  players: Player[];
}

export interface GameState {
  isPlaying: boolean;
  score: number;
  combo: number;
  gameOver: boolean;
}
