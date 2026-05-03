import type { WebSocketMessage, ScoreUpdate, GameResult, Player } from '@/types';

type MessageHandler = (message: WebSocketMessage) => void;

class WebSocketService {
  private ws: WebSocket | null = null;
  private handlers: Map<string, MessageHandler[]> = new Map();
  private reconnectAttempts = 0;
  private maxReconnectAttempts = 5;
  private reconnectDelay = 1000;
  private url: string = '';

  connect(url: string): Promise<void> {
    return new Promise((resolve, reject) => {
      this.url = url;
      
      try {
        this.ws = new WebSocket(url);
        
        this.ws.onopen = () => {
          console.log('WebSocket connected');
          this.reconnectAttempts = 0;
          resolve();
        };
        
        this.ws.onmessage = (event) => {
          try {
            const message: WebSocketMessage = JSON.parse(event.data);
            this.handleMessage(message);
          } catch (error) {
            console.error('Error parsing WebSocket message:', error);
          }
        };
        
        this.ws.onclose = (event) => {
          console.log('WebSocket closed:', event.code, event.reason);
          this.ws = null;
          this.attemptReconnect();
        };
        
        this.ws.onerror = (error) => {
          console.error('WebSocket error:', error);
          reject(error);
        };
      } catch (error) {
        reject(error);
      }
    });
  }

  disconnect(): void {
    if (this.ws) {
      this.ws.close();
      this.ws = null;
    }
    this.handlers.clear();
  }

  send(type: string, payload: unknown): void {
    if (this.ws && this.ws.readyState === WebSocket.OPEN) {
      const message: WebSocketMessage = {
        type,
        payload,
        timestamp: new Date().toISOString()
      };
      this.ws.send(JSON.stringify(message));
    } else {
      console.warn('WebSocket is not open');
    }
  }

  on(type: string, handler: MessageHandler): void {
    if (!this.handlers.has(type)) {
      this.handlers.set(type, []);
    }
    this.handlers.get(type)!.push(handler);
  }

  off(type: string, handler: MessageHandler): void {
    const handlers = this.handlers.get(type);
    if (handlers) {
      const index = handlers.indexOf(handler);
      if (index > -1) {
        handlers.splice(index, 1);
      }
    }
  }

  private handleMessage(message: WebSocketMessage): void {
    const handlers = this.handlers.get(message.type);
    if (handlers) {
      handlers.forEach(handler => handler(message));
    }
  }

  private attemptReconnect(): void {
    if (this.reconnectAttempts < this.maxReconnectAttempts) {
      this.reconnectAttempts++;
      const delay = this.reconnectDelay * Math.pow(2, this.reconnectAttempts - 1);
      
      console.log(`Attempting to reconnect (${this.reconnectAttempts}/${this.maxReconnectAttempts}) in ${delay}ms...`);
      
      setTimeout(() => {
        this.connect(this.url).catch((error) => {
          console.error('Reconnection failed:', error);
          this.attemptReconnect();
        });
      }, delay);
    } else {
      console.error('Max reconnection attempts reached');
    }
  }

  sendReady(playerId: string, isReady: boolean): void {
    this.send('ready', { playerId, ready: isReady });
  }

  sendStartGame(playerId: string, roomId: string): void {
    this.send('start_game', { playerId, roomId });
  }

  sendScoreUpdate(playerId: string, nickname: string, score: number, combo: number): void {
    this.send('score_update', { playerId, nickname, score, combo });
  }

  sendGameOver(playerId: string): void {
    this.send('game_over', { playerId });
  }

  sendRestartGame(playerId: string, roomId: string): void {
    this.send('restart_game', { playerId, roomId });
  }

  sendLeaveRoom(playerId: string, roomId: string): void {
    this.send('leave_room', { playerId, roomId });
  }
}

export const webSocketService = new WebSocketService();
export default WebSocketService;
