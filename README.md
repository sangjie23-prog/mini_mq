# mini_mq

基于 `Java 17 + Spring Boot 3 + Redis` 实现的简易 MQ / 延迟队列 Demo。

这个项目的目标不是替代 Kafka / RabbitMQ，而是用最小可运行原型把消息队列的核心链路跑通，适合作为：

- Java 后端练手项目
- Redis 延迟队列原理 Demo
- 面试项目 / 简历项目
- 后续扩展 ACK、幂等、消费者组、持久化的基础骨架

## 1. 当前已实现功能

- 发送普通消息
- 发送延迟消息
- 自动扫描到期延迟消息并转移到可消费队列
- 消费者自动消费消息
- 消息状态记录与查询
- 消费失败自动重试
- 超过最大重试次数进入死信队列
- 查询死信队列

当前消息状态：

- `PENDING`
- `DELAYED`
- `READY`
- `CONSUMING`
- `SUCCESS`
- `RETRY`
- `DEAD`

## 2. 技术栈

- Java 17
- Spring Boot 3
- Maven
- Redis
- ThreadPoolExecutor
- JUnit 5

## 3. Redis 数据结构设计

### 3.1 普通待消费队列

- Key: `mini-mq:queue:ready`
- 类型: `List`
- 值: `messageId`

### 3.2 延迟消息队列

- Key: `mini-mq:queue:delay`
- 类型: `ZSet`
- member: `messageId`
- score: `executeTime`

### 3.3 消息详情

- Key: `mini-mq:message:{messageId}`
- 类型: `String`
- 值: 消息 JSON

核心字段包括：

- `id`
- `payload`
- `status`
- `retryCount`
- `maxRetryCount`
- `createTime`
- `updateTime`
- `executeTime`
- `lastError`

### 3.4 死信队列

- Key: `mini-mq:queue:dead`
- 类型: `List`
- 值: `messageId`

## 4. 核心流程

### 4.1 普通消息

1. 调用 `POST /api/messages/send`
2. 生成 `messageId`
3. 保存消息详情到 Redis
4. 推入 `ready queue`
5. 后台消费者轮询并消费
6. 成功后状态变为 `SUCCESS`
7. 失败后进入重试
8. 超过最大次数进入死信队列

### 4.2 延迟消息

1. 调用 `POST /api/messages/send-delay`
2. 保存消息详情到 Redis
3. 写入 `delay zset`
4. `@Scheduled` 定时扫描到期消息
5. 到期后转移到 `ready queue`
6. 后续消费流程与普通消息一致

### 4.3 失败重试

当前 Demo 使用一个简单规则模拟失败：

- 当 `payload` 包含 `FAIL` 时，认为消费失败

失败后的处理：

1. 状态改为 `RETRY`
2. `retryCount + 1`
3. 未超过 `maxRetryCount` 时重新投回 `ready queue`
4. 超过 `maxRetryCount` 时进入 `dead queue`

## 5. 项目结构

```text
src/main/java/com/example/minimq
├─ MiniMqApplication.java
├─ config
│  ├─ ExecutorConfig.java
│  └─ RedisConfig.java
├─ constant
│  └─ RedisKeyConstants.java
├─ controller
│  ├─ HealthController.java
│  └─ MessageController.java
├─ dto
│  ├─ MessageResponse.java
│  ├─ SendDelayMessageRequest.java
│  └─ SendMessageRequest.java
├─ model
│  ├─ MessageEntity.java
│  └─ MessageStatus.java
└─ service
   ├─ DelayedMessageScheduler.java
   ├─ MessageConsumer.java
   └─ MessageService.java
```

## 6. 本地运行

### 6.1 环境要求

- JDK 17+
- Maven 3.9+
- Redis 6+

### 6.2 启动 Redis

确保本地 Redis 运行在：

- host: `localhost`
- port: `6379`

### 6.3 启动项目

```bash
mvn spring-boot:run
```

## 7. 接口文档

### 7.1 健康检查

```http
GET /api/health
```

示例：

```bash
curl http://localhost:8080/api/health
```

### 7.2 Redis 连通性检查

```http
GET /api/health/redis
```

示例：

```bash
curl http://localhost:8080/api/health/redis
```

### 7.3 发送普通消息

```http
POST /api/messages/send
Content-Type: application/json
```

请求体：

```json
{
  "payload": "hello mini mq",
  "maxRetryCount": 3
}
```

curl 示例：

```bash
curl -X POST "http://localhost:8080/api/messages/send" ^
  -H "Content-Type: application/json" ^
  -d "{\"payload\":\"hello mini mq\",\"maxRetryCount\":3}"
```

返回示例：

```json
{
  "messageId": "e7e87b44-4de4-4ae0-bd2b-ef43e98f31b1",
  "status": "READY",
  "payload": "hello mini mq",
  "retryCount": 0,
  "maxRetryCount": 3,
  "createTime": 1760000000000,
  "executeTime": null,
  "lastError": null
}
```

### 7.4 发送延迟消息

```http
POST /api/messages/send-delay
Content-Type: application/json
```

请求体：

```json
{
  "payload": "delay message",
  "maxRetryCount": 3,
  "delayMillis": 5000
}
```

curl 示例：

```bash
curl -X POST "http://localhost:8080/api/messages/send-delay" ^
  -H "Content-Type: application/json" ^
  -d "{\"payload\":\"delay message\",\"maxRetryCount\":3,\"delayMillis\":5000}"
```

返回示例：

```json
{
  "messageId": "1fd721ea-b9ba-4d5c-8f2f-1b1234567890",
  "status": "DELAYED",
  "payload": "delay message",
  "retryCount": 0,
  "maxRetryCount": 3,
  "createTime": 1760000000000,
  "executeTime": 1760000005000,
  "lastError": null
}
```

### 7.5 查询消息状态

```http
GET /api/messages/{messageId}
```

curl 示例：

```bash
curl "http://localhost:8080/api/messages/{messageId}"
```

### 7.6 查询死信队列

```http
GET /api/messages/dead
```

curl 示例：

```bash
curl "http://localhost:8080/api/messages/dead"
```

### 7.7 失败重试演示

发送一条会失败的消息：

```bash
curl -X POST "http://localhost:8080/api/messages/send" ^
  -H "Content-Type: application/json" ^
  -d "{\"payload\":\"FAIL-demo\",\"maxRetryCount\":2}"
```

说明：

- `payload` 包含 `FAIL`
- 系统会模拟消费失败
- 最终消息会进入死信队列

## 8. 面试讲解要点

可以从下面几个角度介绍这个项目：

- 为什么不直接上 Kafka / RabbitMQ，而是先做 Redis 版 MVP
- Redis `List + ZSet + String` 如何组合出普通队列、延迟队列和死信队列
- 消息状态为什么要独立存储，如何支持查询与排障
- 延迟消息为什么用 `ZSet score = executeTime`
- 自动消费为什么用 `ThreadPoolExecutor`
- 重试与死信如何保证失败消息不会无限循环
- 当前设计有哪些扩展点：ACK、幂等、消费者组、多 Topic、落库

## 9. 简历亮点

可以直接写成下面这些表述：

- 基于 `Spring Boot + Redis` 设计并实现简易 MQ / 延迟队列 Demo，支持普通消息、延迟消息、自动消费、失败重试和死信队列全链路闭环
- 使用 `Redis List` 实现待消费队列，使用 `Redis ZSet` 实现延迟队列，基于 `score` 维护消息到期时间，实现延迟消息定时转移
- 设计消息状态机，支持 `READY / CONSUMING / SUCCESS / RETRY / DEAD` 等状态流转，提升消息处理链路的可观测性
- 基于 `ThreadPoolExecutor` 实现异步消费模型，结合 `@Scheduled` 实现延迟消息扫描与转移机制
- 设计消费失败自动重试机制，并实现超过最大重试次数后进入死信队列，避免异常消息无限重试

## 10. 后续可扩展方向

- ACK 确认机制
- 消息幂等
- 顺序消费
- 消费者组
- 多 Topic 支持
- 消息持久化落库
- 可视化管理页
- 事务消息
