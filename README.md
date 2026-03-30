# OpenCode Spring Boot Starter

一个基于 **Spring Boot 4.0.1** 的 [OpenCode](https://github.com/opencode-ai/opencode) 集成 Starter，让你通过一个注解 `@EnableOpenCode` 即可在 Spring Boot 应用中完整使用 OpenCode AI 编码 Agent 的全部能力。

## 特性

- **零配置启动** — 自动管理 `opencode serve` 子进程的生命周期（启动、健康检测、重启、优雅关闭）
- **极简接入** — 引入一个 Maven 依赖 + 一个注解，无需手动管理进程或 HTTP 客户端
- **完整 API 封装** — 会话管理、消息发送、事件流订阅、认证管理，全部封装为 Java 友好的接口
- **响应式支持** — SSE 事件流封装为 Reactor `Flux<OpenCodeEvent>`，支持异步消费
- **Spring Actuator 集成** — 暴露 `/actuator/opencode` 端点，支持健康监控
- **可扩展** — 所有核心组件均支持 `@Bean` 覆盖，可按需定制

## 架构

```
┌─────────────────────────────────────────────────────────────┐
│                   你的 Spring Boot 应用                      │
│                                                             │
│   @EnableOpenCode                                          │
│   application.yml: opencode.host / port / auto-start       │
│                                                             │
│   @Autowired OpenCodeChatService  ──►  业务调用入口         │
└──────────────────────┬──────────────────────────────────────┘
                       │  Spring Bean 注入
┌──────────────────────▼──────────────────────────────────────┐
│              opencode-autoconfigure 模块                     │
│                                                             │
│   OpenCodeAutoConfiguration                                │
│     ├── ProcessManager         启动 / 监控 / 重启子进程     │
│     ├── OpenCodeClient         HTTP 请求封装 (RestClient)   │
│     ├── OpenCodeChatService    高层对话服务接口              │
│     ├── SessionManager         Session 生命周期管理          │
│     ├── EventStreamAdapter     SSE 事件流桥接               │
│     └── OpenCodeEndpoint       Actuator 监控端点            │
└──────────────────────┬──────────────────────────────────────┘
                       │  HTTP + SSE (localhost)
┌──────────────────────▼──────────────────────────────────────┐
│                opencode serve 子进程 (:4096)                │
│                                                             │
│   内部调用 Claude / GPT / 本地模型                          │
│   执行 Bash 命令、读写文件、调用 MCP 工具                   │
└─────────────────────────────────────────────────────────────┘
```

## 模块结构

```
opencode-spring-boot-parent/
├── opencode-core/                  # 核心模块：DTO、异常、服务接口、@EnableOpenCode 注解
├── opencode-autoconfigure/         # 自动装配：进程管理、HTTP 客户端、事件流、健康检查
├── opencode-spring-boot-starter/   # 聚合 Starter（用户只需引入此依赖）
└── api/                            # 示例应用：REST/SSE 代理接口
```

| 模块 | 职责 |
|------|------|
| `opencode-core` | 对外暴露 DTO（`SessionDto`, `MessageDto`, `OpenCodeEvent`...）、服务接口（`OpenCodeChatService`, `SessionManager`）、`@EnableOpenCode` 注解 |
| `opencode-autoconfigure` | 实现层：`ProcessManager` 管理子进程、`OpenCodeClient` 封装 HTTP 调用、`EventStreamAdapter` 处理 SSE、自动装配逻辑 |
| `opencode-spring-boot-starter` | 空聚合 JAR，仅依赖 core + autoconfigure，业务方只引这一个 |
| `api` | 示例应用，演示如何在 Spring Boot 中使用 Starter |

## 快速开始

### 环境要求

- Java 17+
- Maven 3.6+
- [OpenCode](https://github.com/opencode-ai/opencode) CLI 已安装（如使用 `auto-start: true`）

### 1. 引入依赖

```xml
<dependency>
    <groupId>com.xie</groupId>
    <artifactId>opencode-spring-boot-starter</artifactId>
    <version>1.2.0-SNAPSHOT</version>
</dependency>
```

### 2. 启用注解

```java
@SpringBootApplication
@EnableOpenCode
public class MyApp {
    public static void main(String[] args) {
        SpringApplication.run(MyApp.class, args);
    }
}
```

### 3. 配置

```yaml
# application.yml
opencode:
  enabled: true
  host: 127.0.0.1
  port: 4096
  auto-start: true                    # 是否自动启动 opencode serve 子进程
  connect-timeout: 5s
  read-timeout: 5m
  password: ${OPENCODE_PASSWORD:}     # OpenCode 服务认证密码
  api-key: ${ANTHROPIC_API_KEY:}      # AI 模型 API Key
```

### 4. 使用

```java
@Service
public class MyService {

    @Autowired
    private OpenCodeChatService chatService;

    // 同步调用：一次性获取完整结果
    public String ask(String prompt) {
        return chatService.runAndCollect(prompt).block();
    }

    // 异步调用：订阅实时事件流
    public void streamAsk(String prompt) {
        String sessionId = chatService.createConversation();
        chatService.submitMessage(sessionId, prompt);
        chatService.streamConversation(sessionId)
            .subscribe(event -> System.out.println(event.getType() + ": " + event.getContent()));
    }
}
```

## 配置项

| 配置项 | 默认值 | 说明 |
|--------|--------|------|
| `opencode.enabled` | `true` | 是否启用 Starter |
| `opencode.host` | `127.0.0.1` | OpenCode 服务地址 |
| `opencode.port` | `4096` | OpenCode 服务端口 |
| `opencode.auto-start` | `true` | 是否自动启动 `opencode serve` 子进程 |
| `opencode.connect-timeout` | `5s` | HTTP 连接超时 |
| `opencode.read-timeout` | `5m` | HTTP 读取超时（AI 响应可能较慢） |
| `opencode.executable-path` | `opencode` | OpenCode CLI 可执行文件路径 |
| `opencode.password` | 空 | OpenCode 服务认证密码 |
| `opencode.api-key` | 空 | AI 模型 API Key |
| `opencode.directory` | 空 | OpenCode 工作目录 |
| `opencode.workspace` | 空 | OpenCode 工作空间路径 |

## 示例应用 API

示例应用（`api` 模块）暴露以下 REST 接口：

### 进程管理

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/opencode/process/start` | 启动 OpenCode 进程 |
| POST | `/api/opencode/process/restart` | 重启 OpenCode 进程 |
| GET | `/api/opencode/process` | 查询进程状态 |

### 会话管理

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/opencode/sessions` | 创建会话 |
| GET | `/api/opencode/sessions/{sessionId}` | 查询会话详情 |
| DELETE | `/api/opencode/sessions/{sessionId}` | 删除会话 |
| POST | `/api/opencode/sessions/{sessionId}/messages` | 发送消息 |
| GET | `/api/opencode/sessions/{sessionId}/events` | 订阅 SSE 事件流 |
| POST | `/api/opencode/run` | 一次性运行并返回结果 |

### 聊天接口

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/chat/bootstrap` | 初始化连接 |
| POST | `/api/chat/conversations/list` | 列出所有对话 |
| POST | `/api/chat/conversations/create` | 创建对话 |
| POST | `/api/chat/conversations/rename` | 重命名对话 |
| POST | `/api/chat/conversations/get` | 获取对话详情 |
| POST | `/api/chat/conversations/status` | 获取对话状态 |
| POST | `/api/chat/conversations/poll` | 轮询对话更新 |
| POST | `/api/chat/conversations/delete` | 删除对话 |
| POST | `/api/chat/conversations/messages/submit` | 异步发送消息 |
| POST | `/api/chat/conversations/messages/sync` | 同步发送消息 |
| POST | `/api/chat/conversations/abort` | 中止对话 |
| GET | `/api/chat/conversations/stream` | SSE 事件流 |
| POST | `/api/chat/settings/auth/save` | 保存认证配置 |
| POST | `/api/chat/settings/auth/remove` | 移除认证配置 |
| POST | `/api/chat/settings/preferences/save` | 更新偏好设置 |

### Actuator

| 路径 | 说明 |
|------|------|
| `/actuator/opencode` | OpenCode 服务状态、配置信息、模型目录 |

## 构建

```bash
# 确保 JAVA_HOME 指向 JDK 17+
mvn clean package
```

运行示例应用：

```bash
mvn -pl api spring-boot:run
```

## 技术栈

- Java 17
- Spring Boot 4.0.1 / Spring Framework 7.x
- Spring WebFlux / Project Reactor（响应式流）
- Spring Actuator（健康监控）
- Jackson（JSON 序列化）
- RestClient + WebClient（HTTP 通信）

## 自定义覆盖

Starter 中所有核心组件均使用 `@ConditionalOnMissingBean` 注册，你可以通过 `@Bean` 覆盖任意组件：

```java
@Configuration
public class MyConfig {

    @Bean
    public OpenCodeChatService openCodeChatService(OpenCodeClient client) {
        // 你的自定义实现
        return new MyCustomChatService(client);
    }
}
```

## License

本项目仅供学习和研究使用。
