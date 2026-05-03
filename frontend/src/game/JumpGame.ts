export interface Platform {
  x: number;
  y: number;
  width: number;
  height: number;
  color: string;
}

export interface PlayerState {
  x: number;
  y: number;
  width: number;
  height: number;
  vx: number;
  vy: number;
  isJumping: boolean;
  isCharging: boolean;
  chargeTime: number;
  maxChargeTime: number;
}

export type GameOverCallback = (score: number) => void;
export type ScoreUpdateCallback = (score: number, combo: number) => void;

export class JumpGame {
  private canvas: HTMLCanvasElement;
  private ctx: CanvasRenderingContext2D;
  private width: number;
  private height: number;
  
  private player: PlayerState;
  private platforms: Platform[];
  private currentPlatformIndex: number;
  private nextPlatform: Platform | null;
  
  private score: number;
  private combo: number;
  private isGameOver: boolean;
  private gameStarted: boolean;
  
  private gravity: number;
  private chargePower: number;
  
  private onGameOver: GameOverCallback | null;
  private onScoreUpdate: ScoreUpdateCallback | null;
  
  private animationFrameId: number | null;
  private lastTime: number;
  
  private colors: string[] = [
    '#FF6B6B', '#4ECDC4', '#45B7D1', '#96CEB4',
    '#FFEAA7', '#DDA0DD', '#98D8C8', '#F7DC6F',
    '#BB8FCE', '#85C1E9', '#F8B739', '#E74C3C'
  ];

  constructor(canvas: HTMLCanvasElement) {
    this.canvas = canvas;
    this.ctx = canvas.getContext('2d')!;
    this.width = canvas.width;
    this.height = canvas.height;
    
    this.player = {
      x: 0,
      y: 0,
      width: 30,
      height: 50,
      vx: 0,
      vy: 0,
      isJumping: false,
      isCharging: false,
      chargeTime: 0,
      maxChargeTime: 2000
    };
    
    this.platforms = [];
    this.currentPlatformIndex = 0;
    this.nextPlatform = null;
    
    this.score = 0;
    this.combo = 0;
    this.isGameOver = false;
    this.gameStarted = false;
    
    this.gravity = 0.5;
    this.chargePower = 0.015;
    
    this.onGameOver = null;
    this.onScoreUpdate = null;
    
    this.animationFrameId = null;
    this.lastTime = 0;
    
    this.init();
  }

  private init(): void {
    this.platforms = [];
    this.score = 0;
    this.combo = 0;
    this.isGameOver = false;
    this.currentPlatformIndex = 0;
    
    const startPlatform: Platform = {
      x: this.width / 2 - 60,
      y: this.height - 150,
      width: 120,
      height: 20,
      color: this.getRandomColor()
    };
    
    this.platforms.push(startPlatform);
    
    this.player.x = startPlatform.x + startPlatform.width / 2 - this.player.width / 2;
    this.player.y = startPlatform.y - this.player.height;
    this.player.vx = 0;
    this.player.vy = 0;
    this.player.isJumping = false;
    this.player.isCharging = false;
    this.player.chargeTime = 0;
    
    this.generateNextPlatform();
  }

  private getRandomColor(): string {
    return this.colors[Math.floor(Math.random() * this.colors.length)];
  }

  private generateNextPlatform(): void {
    const lastPlatform = this.platforms[this.platforms.length - 1];
    
    const minDistance = 80;
    const maxDistance = 200;
    const distance = minDistance + Math.random() * (maxDistance - minDistance);
    
    const directions = [1, -1];
    const direction = directions[Math.floor(Math.random() * directions.length)];
    
    const minWidth = 60;
    const maxWidth = 120;
    const width = minWidth + Math.random() * (maxWidth - minWidth);
    
    const newPlatform: Platform = {
      x: lastPlatform.x + lastPlatform.width / 2 + distance * direction - width / 2,
      y: lastPlatform.y - 50 - Math.random() * 80,
      width: width,
      height: 20,
      color: this.getRandomColor()
    };
    
    this.nextPlatform = newPlatform;
  }

  start(): void {
    this.gameStarted = true;
    this.init();
    this.lastTime = performance.now();
    this.gameLoop();
  }

  stop(): void {
    if (this.animationFrameId !== null) {
      cancelAnimationFrame(this.animationFrameId);
      this.animationFrameId = null;
    }
    this.gameStarted = false;
  }

  startCharging(): void {
    if (!this.gameStarted || this.isGameOver || this.player.isJumping || this.player.isCharging) {
      return;
    }
    this.player.isCharging = true;
    this.player.chargeTime = 0;
  }

  release(): void {
    if (!this.gameStarted || this.isGameOver || !this.player.isCharging) {
      return;
    }
    
    const chargePercent = Math.min(this.player.chargeTime / this.player.maxChargeTime, 1);
    const power = chargePercent * this.chargePower;
    
    const currentPlatform = this.platforms[this.currentPlatformIndex];
    const targetPlatform = this.nextPlatform;
    
    if (targetPlatform) {
      const targetX = targetPlatform.x + targetPlatform.width / 2;
      const currentX = currentPlatform.x + currentPlatform.width / 2;
      const dx = targetX - currentX;
      
      const angle = dx > 0 ? -Math.PI / 4 - Math.random() * 0.2 : -Math.PI * 3 / 4 + Math.random() * 0.2;
      
      const velocity = power * 800 + 200;
      
      this.player.vx = Math.cos(angle) * velocity;
      this.player.vy = Math.sin(angle) * velocity;
    }
    
    this.player.isJumping = true;
    this.player.isCharging = false;
    this.player.chargeTime = 0;
  }

  private gameLoop(): void {
    if (!this.gameStarted) return;
    
    const currentTime = performance.now();
    const deltaTime = currentTime - this.lastTime;
    this.lastTime = currentTime;
    
    this.update(deltaTime);
    this.render();
    
    this.animationFrameId = requestAnimationFrame(() => this.gameLoop());
  }

  private update(deltaTime: number): void {
    if (this.isGameOver) return;
    
    if (this.player.isCharging) {
      this.player.chargeTime += deltaTime;
    }
    
    if (this.player.isJumping) {
      this.player.vy += this.gravity;
      
      this.player.x += this.player.vx * (deltaTime / 16);
      this.player.y += this.player.vy * (deltaTime / 16);
      
      this.checkLanding();
    }
  }

  private checkLanding(): void {
    if (this.player.vy <= 0) return;
    
    const playerBottom = this.player.y + this.player.height;
    const playerCenterX = this.player.x + this.player.width / 2;
    
    const currentPlatform = this.platforms[this.currentPlatformIndex];
    const nextPlatform = this.nextPlatform;
    
    if (nextPlatform) {
      if (this.isOnPlatform(playerCenterX, playerBottom, nextPlatform)) {
        this.player.y = nextPlatform.y - this.player.height;
        this.player.vx = 0;
        this.player.vy = 0;
        this.player.isJumping = false;
        
        const platformCenter = nextPlatform.x + nextPlatform.width / 2;
        const distanceFromCenter = Math.abs(playerCenterX - platformCenter);
        const halfWidth = nextPlatform.width / 2;
        
        let points = 10;
        let isPerfect = false;
        
        if (distanceFromCenter < 10) {
          points = 100;
          isPerfect = true;
          this.combo++;
        } else if (distanceFromCenter < halfWidth * 0.3) {
          points = 50;
          this.combo++;
        } else if (distanceFromCenter < halfWidth * 0.6) {
          points = 20;
          this.combo = 0;
        } else {
          this.combo = 0;
        }
        
        if (this.combo > 1 && isPerfect) {
          points += (this.combo - 1) * 10;
        }
        
        this.score += points;
        
        this.platforms.push(nextPlatform);
        this.currentPlatformIndex++;
        
        if (this.platforms.length > 5) {
          this.platforms.shift();
          this.currentPlatformIndex--;
        }
        
        this.generateNextPlatform();
        this.centerCamera();
        
        if (this.onScoreUpdate) {
          this.onScoreUpdate(this.score, this.combo);
        }
        
        return;
      }
    }
    
    const allPlatforms = [...this.platforms];
    if (nextPlatform) allPlatforms.push(nextPlatform);
    
    for (const platform of allPlatforms) {
      if (this.isOnPlatform(playerCenterX, playerBottom, platform)) {
        this.player.y = platform.y - this.player.height;
        this.player.vx = 0;
        this.player.vy = 0;
        this.player.isJumping = false;
        this.combo = 0;
        return;
      }
    }
    
    if (this.player.y > this.height + 200) {
      this.gameOver();
    }
  }

  private isOnPlatform(playerX: number, playerY: number, platform: Platform): boolean {
    const playerBottomY = playerY;
    const platformTopY = platform.y;
    const platformBottomY = platform.y + platform.height;
    
    const isOnTop = playerBottomY >= platformTopY && playerBottomY <= platformBottomY + 10;
    const isWithinX = playerX >= platform.x && playerX <= platform.x + platform.width;
    
    return isOnTop && isWithinX;
  }

  private centerCamera(): void {
    const targetPlatform = this.platforms[this.currentPlatformIndex];
    if (!targetPlatform) return;
    
    const offsetY = this.height / 2 - (targetPlatform.y + targetPlatform.height / 2);
    const offsetX = this.width / 2 - (targetPlatform.x + targetPlatform.width / 2);
    
    this.platforms.forEach(p => {
      p.y += offsetY;
      p.x += offsetX;
    });
    
    if (this.nextPlatform) {
      this.nextPlatform.y += offsetY;
      this.nextPlatform.x += offsetX;
    }
    
    this.player.y += offsetY;
    this.player.x += offsetX;
  }

  private gameOver(): void {
    this.isGameOver = true;
    this.player.isJumping = false;
    
    if (this.onGameOver) {
      this.onGameOver(this.score);
    }
  }

  private render(): void {
    this.ctx.clearRect(0, 0, this.width, this.height);
    
    this.drawBackground();
    this.drawPlatforms();
    this.drawPlayer();
    this.drawUI();
  }

  private drawBackground(): void {
    const gradient = this.ctx.createLinearGradient(0, 0, 0, this.height);
    gradient.addColorStop(0, '#87CEEB');
    gradient.addColorStop(1, '#E0F7FA');
    this.ctx.fillStyle = gradient;
    this.ctx.fillRect(0, 0, this.width, this.height);
  }

  private drawPlatforms(): void {
    const allPlatforms = [...this.platforms];
    if (this.nextPlatform) allPlatforms.push(this.nextPlatform);
    
    allPlatforms.forEach(platform => {
      this.ctx.fillStyle = platform.color;
      this.ctx.fillRect(platform.x, platform.y, platform.width, platform.height);
      
      this.ctx.fillStyle = 'rgba(0, 0, 0, 0.1)';
      this.ctx.fillRect(platform.x, platform.y + platform.height, platform.width, 10);
      
      this.ctx.fillStyle = 'rgba(255, 255, 255, 0.5)';
      this.ctx.fillRect(platform.x, platform.y, platform.width, 5);
      
      const centerX = platform.x + platform.width / 2;
      this.ctx.beginPath();
      this.ctx.arc(centerX, platform.y + platform.height / 2, 5, 0, Math.PI * 2);
      this.ctx.fillStyle = 'rgba(255, 255, 255, 0.8)';
      this.ctx.fill();
    });
  }

  private drawPlayer(): void {
    const x = this.player.x;
    const y = this.player.y;
    const width = this.player.width;
    const height = this.player.height;
    
    const scale = 1 + (this.player.isCharging ? this.player.chargeTime / this.player.maxChargeTime * 0.3 : 0);
    
    const compressedHeight = height / scale;
    const compressedWidth = width * scale;
    
    const offsetX = (width - compressedWidth) / 2;
    const offsetY = height - compressedHeight;
    
    this.ctx.fillStyle = '#2C3E50';
    this.ctx.beginPath();
    this.ctx.ellipse(
      x + width / 2 + offsetX,
      y + height / 2 + offsetY,
      compressedWidth / 2,
      compressedHeight / 2,
      0, 0, Math.PI * 2
    );
    this.ctx.fill();
    
    this.ctx.fillStyle = '#FFFFFF';
    this.ctx.beginPath();
    this.ctx.arc(x + width / 2 - 5 + offsetX, y + height / 3 + offsetY, 5, 0, Math.PI * 2);
    this.ctx.arc(x + width / 2 + 5 + offsetX, y + height / 3 + offsetY, 5, 0, Math.PI * 2);
    this.ctx.fill();
    
    this.ctx.fillStyle = '#000000';
    this.ctx.beginPath();
    this.ctx.arc(x + width / 2 - 5 + offsetX, y + height / 3 + offsetY, 2, 0, Math.PI * 2);
    this.ctx.arc(x + width / 2 + 5 + offsetX, y + height / 3 + offsetY, 2, 0, Math.PI * 2);
    this.ctx.fill();
  }

  private drawUI(): void {
    this.ctx.fillStyle = 'rgba(0, 0, 0, 0.7)';
    this.ctx.font = 'bold 24px Arial';
    this.ctx.textAlign = 'left';
    this.ctx.fillText(`分数: ${this.score}`, 20, 40);
    
    if (this.combo > 0) {
      this.ctx.fillStyle = '#FF6B6B';
      this.ctx.fillText(`连击: ${this.combo}x`, 20, 70);
    }
    
    if (this.player.isCharging) {
      const chargePercent = Math.min(this.player.chargeTime / this.player.maxChargeTime, 1);
      
      const barWidth = 200;
      const barHeight = 20;
      const barX = (this.width - barWidth) / 2;
      const barY = this.height - 60;
      
      this.ctx.fillStyle = 'rgba(0, 0, 0, 0.3)';
      this.ctx.fillRect(barX, barY, barWidth, barHeight);
      
      const gradient = this.ctx.createLinearGradient(barX, 0, barX + barWidth, 0);
      gradient.addColorStop(0, '#4ECDC4');
      gradient.addColorStop(1, '#FF6B6B');
      this.ctx.fillStyle = gradient;
      this.ctx.fillRect(barX, barY, barWidth * chargePercent, barHeight);
      
      this.ctx.strokeStyle = '#FFFFFF';
      this.ctx.lineWidth = 2;
      this.ctx.strokeRect(barX, barY, barWidth, barHeight);
      
      this.ctx.fillStyle = '#FFFFFF';
      this.ctx.font = 'bold 14px Arial';
      this.ctx.textAlign = 'center';
      this.ctx.fillText('蓄力中...', this.width / 2, barY - 10);
    }
    
    if (this.isGameOver) {
      this.ctx.fillStyle = 'rgba(0, 0, 0, 0.7)';
      this.ctx.fillRect(0, 0, this.width, this.height);
      
      this.ctx.fillStyle = '#FFFFFF';
      this.ctx.font = 'bold 48px Arial';
      this.ctx.textAlign = 'center';
      this.ctx.fillText('游戏结束', this.width / 2, this.height / 2 - 50);
      
      this.ctx.font = 'bold 32px Arial';
      this.ctx.fillText(`最终得分: ${this.score}`, this.width / 2, this.height / 2 + 20);
    }
  }

  getScore(): number {
    return this.score;
  }

  getCombo(): number {
    return this.combo;
  }

  isOver(): boolean {
    return this.isGameOver;
  }

  setOnGameOver(callback: GameOverCallback): void {
    this.onGameOver = callback;
  }

  setOnScoreUpdate(callback: ScoreUpdateCallback): void {
    this.onScoreUpdate = callback;
  }
}
