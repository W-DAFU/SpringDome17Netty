```markdown
# Netty 多身份聊天系统

## 项目简介
本项目是基于 Spring Boot 3.5.12 + Netty 4.1.100 构建的**高性能实时聊天系统**。
支持普通用户、企业、平台管理员三种身份，提供点对点聊天、分组广播（通知所有用户/所有企业/全员）等功能。
通过 JWT 鉴权实现连接认证，并支持心跳保活、在线统计、广播权限开关等高级特性。

## 核心功能
- **多身份系统**：USER（普通用户）、ENTERPRISE（企业）、PLATFORM（平台管理员）
- **点对点聊天**：支持 用户↔用户、企业↔企业、用户↔企业 互相通信
- **丰富广播能力**：
  - BROADCAST_USER    → 通知所有普通用户（仅 PLATFORM 可发）
  - BROADCAST_ENTERPRISE → 通知所有企业（仅 PLATFORM 可发）
  - BROADCAST_ALL     → 通知所有在线人员（仅 PLATFORM 可发）
- **广播权限开关**：通过配置文件动态控制哪些角色可以发送广播（支持 ALL 全开）
- **多媒体消息**：支持 TEXT、IMAGE、VIDEO、CARD 等消息类型
- **安全鉴权**：微信握手阶段通过 URL 参数传递 JWT Token，完成身份绑定
- **心跳检测**：读空闲超时自动断开连接，释放资源
- **在线统计**：提供 REST 接口查看各类型用户在线人数及总数
- **高并发支持**：Netty Epoll/零拷贝/内存池，单机可支撑 10 万+ 长连接

## 技术栈
| 层面 | 技术 |
|------|------|
| 后端框架 | Spring Boot 3.5.12 |
| 网络通信 | Netty 4.1.100 |
| 认证方式 | JWT (auth0-java-jwt) |
| 序列化 | FastJSON |
| 构建工具 | Maven |
| Java版本 | 17 |
| 前端演示 | Uniapp (H5/App/小程序) |

## 项目结构
```
src/main/java/org/dafu/springdome17netty/
├── config
│   └── GlobalCorsConfig.java          # 跨域配置
├── chat
│   ├── config
│   │   ├── BroadcastProperties.java   # 广播权限配置映射
│   │   └── NettyProperties.java       # Netty 参数配置映射
│   ├── constant
│   │   └── AttributeKeys.java         # Channel 属性 Key 常量
│   ├── handler
│   │   ├── AuthHandshakeHandler.java  # WebSocket 握手认证
│   │   └── ChatMessageHandler.java    # 业务消息+心跳管理
│   ├── initializer
│   │   └── WebSocketChannelInitializer.java  # Channel 初始化
│   ├── lifecycle
│   │   └── ChatWebSocketServer.java   # Netty 服务器生命周期
│   ├── model
│   │   ├── ChatMessage.java           # 消息实体
│   │   ├── UserInfo.java              # 用户连接信息
│   │   └── UserType.java              # 用户类型枚举
│   ├── repository
│   │   └── UserChannelRepository.java # 连接仓库（区分身份）
│   ├── routing
│   │   └── MessageDispatcher.java     # 消息路由与权限
│   └── util
│       └── JwtUtils.java              # JWT 工具类
├── controller
│   └── MonitorController.java         # 监控端点（在线统计/获取Token）
└── SpringDome17NettyApplication.java  # 启动入口
```

## 快速开始
### 1. 环境要求
- JDK 17+
- Maven 3.6+
- 确保 `9090` 和 `8080` 端口未被占用

### 2. 启动后端
```bash
# 克隆/下载项目后进入目录
cd SpringDome17Netty
mvn clean package -DskipTests
java -jar target/SpringDome17Netty-0.0.1-SNAPSHOT.jar
```

启动成功后控制台会输出：
```
Netty WebSocket 服务器启动完成，监听端口: 9090
```

### 3. 获取 Token
使用浏览器或 HTTP 客户端访问：
```
http://localhost:8080/monitor/token?userId=admin1&type=PLATFORM
```
参数说明：
- `userId` ：用户唯一标识（企业请以 `ent_` 开头，如 `ent_abc`）
- `type` ：身份类型，可选 `USER` / `ENTERPRISE` / `PLATFORM`
- `expireMs` ：Token 过期毫秒数（默认 86400000 = 24小时）

### 4. 连接 WebSocket
客户端连接地址格式：
```
ws://localhost:9090/ws?token=你的JWT令牌
```
以 Uniapp 前端为例，WebSocket 管理类会自动拼接 token。

### 5. 发送消息示例
```json
// 点对点聊天
{"type":"SINGLE","from":"user1","to":"user2","contentType":"TEXT","content":"你好","timestamp":1713000000000}

// 通知所有用户（仅PLATFORM可发）
{"type":"BROADCAST_USER","from":"admin1","contentType":"TEXT","content":"系统通知","timestamp":1713000000000}

// 通知所有企业（仅PLATFORM可发）
{"type":"BROADCAST_ENTERPRISE","from":"admin1","contentType":"TEXT","content":"企业通知","timestamp":1713000000000}

// 通知所有人（仅PLATFORM可发）
{"type":"BROADCAST_ALL","from":"admin1","contentType":"TEXT","content":"全员公告","timestamp":1713000000000}
```

## 配置说明
`application.yml` 中可自定义的配置：
```yaml
netty.websocket.port: 9090           # WebSocket 监听端口
broadcast.allowed-roles: PLATFORM    # 允许发送广播的角色（多个用逗号分隔，支持 ALL）
jwt.secret: .................................   # JWT 签名密钥（生产环境务必修改）
```

广播权限组合示例：
- `PLATFORM` → 仅管理员可广播
- `PLATFORM,ENTERPRISE` → 管理员+企业可广播
- `ALL` → 所有身份都可以广播

## 在线统计接口
`GET /monitor/online`
```json
{
    "USER": 158,
    "ENTERPRISE": 42,
    "PLATFORM": 2,
    "TOTAL": 202
}
```

## 前端对接（Uniapp 示例）
项目附带了完整的 Uniapp 前端界面，支持：
- 登录选择身份（USER / ENTERPRISE / PLATFORM）
- 多身份聊天界面（仅 PLATFORM 可见广播按钮）
- 文本、图片、视频、卡片消息展示
- WebSocket 自动重连、心跳保活

使用时请将前端工程中的 `common/api.js` 和 `common/websocket.js` 内的 IP 地址修改为后端实际地址。

## 性能优化
- 使用 Epoll 模型（Linux 环境自动启用）
- 内存池分配（PooledByteBufAllocator）
- 读空闲超时释放无效连接（默认 300 秒）
- JVM 参数建议：`-Xms4g -Xmx4g -XX:MaxDirectMemorySize=2g -XX:+UseG1GC`

## 注意事项
1. 企业ID在企业身份登录时必须使用 `ent_` 前缀，以便系统正确路由单聊消息。
2. 生产环境请务必更换 `jwt.secret` 为随机长字符串，并开启 HTTPS/wss。
3. 广播功能默认仅限 PLATFORM 角色，可根据业务需要在 `application.yml` 中扩展。
4. 本系统为单机架构，若需水平扩展可引入 Redis Pub/Sub 或 RocketMQ 实现消息跨节点路由。
```

这份 HELP.md 涵盖了项目介绍、功能、结构、快速开始、配置说明以及前端对接等全部内容，可直接使用。
