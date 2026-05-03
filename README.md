# 跳一跳 - 多人竞技游戏

一款基于 Java Spring Boot 后端 + Vue 3 前端的局域网多人竞技游戏。在经典"跳一跳"玩法基础上，增加房间管理与实时比分同步功能。

## 功能特性

### 核心玩法
- **蓄力跳跃**：按住鼠标蓄力，松开跳跃到下一个平台
- **得分机制**：落点越接近平台中心得分越高（100/50/20/10分）
- **连击加分**：连续完美命中可获得连击加分
- **游戏结束**：掉落平台则游戏结束

### 多人比赛流程
1. **创建/加入房间**：玩家输入昵称，创建房间或加入已有房间
2. **准备与开始**：所有玩家准备后，房主开始比赛，3秒倒计时
3. **实时比分**：每位玩家独立游戏，分数实时上报并广播
4. **比赛结束**：所有玩家完成后展示最终排名和领奖台
5. **重新比赛**：房主可发起新一轮比赛

### 技术特性
- **实时通信**：WebSocket 实现双向实时通信
- **断线重连**：支持玩家断线后一定时间内重连恢复
- **反作弊**：简单的分数递增验证和游戏结束锁定
- **跨设备**：局域网内多设备可连接同一服务器

## 技术栈

### 后端
- **Java 17**
- **Spring Boot 3.2**
- **Spring WebSocket**
- **H2 Database**（嵌入式内存数据库）
- **Lombok**

### 前端
- **Vue 3**
- **TypeScript**
- **Pinia**（状态管理）
- **Vue Router**（路由管理）
- **Vite**（构建工具）
- **Canvas 2D**（游戏渲染）

## 项目结构

```
jumpGame/
├── backend/                    # 后端项目
│   ├── pom.xml                # Maven 配置
│   └── src/main/
│       ├── java/com/jumpgame/
│       │   ├── JumpGameApplication.java    # 启动类
│       │   ├── config/                       # 配置类
│       │   │   ├── WebSocketConfig.java
│       │   │   └── WebConfig.java
│       │   ├── controller/                   # 控制器
│       │   │   └── RoomController.java
│       │   ├── model/                        # 模型类
│       │   │   ├── Player.java
│       │   │   └── Room.java
│       │   ├── message/                      # 消息 DTO
│       │   │   ├── WebSocketMessage.java
│       │   │   ├── CreateRoomRequest.java
│       │   │   ├── JoinRoomRequest.java
│       │   │   ├── RoomInfo.java
│       │   │   ├── ScoreUpdate.java
│       │   │   └── GameResult.java
│       │   ├── service/                      # 服务类
│       │   │   ├── RoomService.java
│       │   │   ├── GameService.java
│       │   │   └── AntiCheatService.java
│       │   └── websocket/                    # WebSocket 处理器
│       │       └── GameWebSocketHandler.java
│       └── resources/
│           └── application.yml                # 配置文件
│
└── frontend/                   # 前端项目
    ├── package.json           # 依赖配置
    ├── vite.config.ts         # Vite 配置
    ├── tsconfig.json          # TypeScript 配置
    ├── index.html             # HTML 入口
    └── src/
        ├── main.ts            # 应用入口
        ├── App.vue            # 根组件
        ├── style.css          # 全局样式
        ├── types/             # 类型定义
        │   └── index.ts
        ├── router/            # 路由配置
        │   └── index.ts
        ├── stores/            # 状态管理
        │   ├── userStore.ts
        │   └── roomStore.ts
        ├── services/          # 服务层
        │   ├── api.ts         # HTTP API
        │   └── websocket.ts   # WebSocket 服务
        ├── game/              # 游戏引擎
        │   └── JumpGame.ts
        └── views/             # 视图组件
            ├── HomeView.vue   # 首页
            ├── RoomView.vue   # 房间界面
            └── GameView.vue   # 游戏界面
```

## 快速开始

### 环境要求
- JDK 17+
- Maven 3.8+
- Node.js 18+
- npm 或 yarn

### 安装和运行

#### 1. 启动后端服务

```bash
cd backend

# 使用 Maven 构建并运行
mvn spring-boot:run

# 或者先打包再运行
mvn clean package
java -jar target/jump-game-1.0.0.jar
```

后端服务将在 `http://localhost:8080` 启动。

#### 2. 启动前端服务

```bash
cd frontend

# 安装依赖
npm install

# 启动开发服务器
npm run dev
```

前端服务将在 `http://localhost:3000` 启动。

#### 3. 访问应用

打开浏览器访问 `http://localhost:3000` 即可使用。

### 局域网多人游戏

局域网内其他设备可以通过服务器的局域网 IP 地址访问：

1. 查找服务器的局域网 IP（Windows 下使用 `ipconfig`，Linux/Mac 下使用 `ifconfig`）
2. 其他设备浏览器访问：`http://<服务器IP>:3000`

## 游戏说明

### 创建房间
1. 输入你的昵称
2. 点击"创建房间"按钮
3. 系统会生成一个6位字母数字的房间号

### 加入房间
1. 输入你的昵称
2. 输入房间号或从房间列表选择
3. 点击"加入房间"按钮

### 游戏玩法
1. 在房间内点击"准备"按钮
2. 所有玩家准备后，房主点击"开始游戏"
3. 3秒倒计时后游戏开始
4. **按住鼠标**蓄力，**松开鼠标**跳跃
5. 跳得越精准，得分越高
6. 掉落平台则游戏结束

### 得分规则
- **完美命中**（中心10像素内）：100分
- **优秀**（半径30%内）：50分
- **良好**（半径60%内）：20分
- **普通**：10分
- **连击加分**：连续完美命中可额外获得连击加分

## API 接口

### HTTP 接口

#### 创建房间
```
POST /api/rooms
Content-Type: application/json

{
  "nickname": "玩家昵称",
  "maxPlayers": 8  // 可选，默认8人
}

Response:
{
  "roomId": "ABC123",
  "playerId": "uuid",
  "nickname": "玩家昵称",
  "isHost": true,
  "sessionId": "session-id"
}
```

#### 加入房间
```
POST /api/rooms/{roomId}/join
Content-Type: application/json

{
  "roomId": "ABC123",
  "nickname": "玩家昵称"
}

Response: 同创建房间
```

#### 获取房间列表
```
GET /api/rooms

Response:
[
  {
    "roomId": "ABC123",
    "roomName": "Room-ABC123",
    "hostNickname": "房主",
    "currentPlayers": 2,
    "maxPlayers": 8
  }
]
```

### WebSocket 消息

#### 连接
```
ws://localhost:8080/ws
```

#### 消息格式
```json
{
  "type": "消息类型",
  "payload": {},
  "timestamp": "ISO时间戳"
}
```

#### 客户端发送的消息
| 类型 | 描述 | 数据 |
|------|------|------|
| `ready` | 准备/取消准备 | `{ playerId, ready }` |
| `start_game` | 开始游戏（房主） | `{ playerId, roomId }` |
| `score_update` | 上报分数 | `{ playerId, nickname, score, combo }` |
| `game_over` | 游戏结束 | `{ playerId }` |
| `restart_game` | 重新开始 | `{ playerId, roomId }` |
| `leave_room` | 退出房间 | `{ playerId, roomId }` |

#### 服务器发送的消息
| 类型 | 描述 | 数据 |
|------|------|------|
| `room_update` | 房间状态更新 | `RoomInfo` |
| `countdown` | 倒计时 | `{ seconds }` |
| `game_start` | 游戏开始 | `{ startTime }` |
| `score_broadcast` | 分数广播 | `ScoreUpdate` |
| `player_finished` | 玩家完成 | `{ playerId, nickname, score }` |
| `game_finished` | 游戏结束 | `GameResult` |
| `game_restarted` | 游戏重置 | `{}` |
| `error` | 错误消息 | `{ message }` |

## 配置说明

### 后端配置（application.yml）
```yaml
app:
  game:
    max-players-per-room: 8      # 每房间最大人数
    reconnect-timeout-seconds: 60  # 断线重连超时时间
    max-score-increment: 150       # 单次最大得分增量（反作弊）
```

## 性能指标

- 房间创建/加入响应：≤ 100ms
- WebSocket 消息广播延迟（同房间）：≤ 50ms（局域网）
- 支持最大并发房间数：50 个（单节点）
- 每房间最大人数：8 人
- 游戏客户端帧率：60fps

## 开发说明

### 后端开发
```bash
cd backend

# 编译
mvn compile

# 测试
mvn test

# 打包
mvn package
```

### 前端开发
```bash
cd frontend

# 开发模式（热更新）
npm run dev

# 构建生产版本
npm run build

# 预览生产版本
npm run preview
```

## 许可证

MIT License

## 贡献

欢迎提交 Issue 和 Pull Request！
