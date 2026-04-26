我想用 Vibe Coding 开发一个 Java 后端项目：简易 MQ / 延迟队列 Demo。

你将作为资深 Java 后端工程师，帮我用可迭代的方式快速做出可运行原型。

技术栈：
- Java 17
- Spring Boot 3
- Maven
- Redis
- ThreadPoolExecutor
- JUnit 5
- 暂时不使用 Kafka / RabbitMQ / RocketMQ
- MVP 阶段先不接 MySQL

项目目标：
实现一个简化消息队列，支持：
1. 生产者发送普通消息
2. 生产者发送延迟消息
3. 消费者自动消费消息
4. 消息状态记录
5. 消费失败自动重试
6. 超过最大重试次数进入死信队列

进阶功能，暂时不要实现，只在架构上预留扩展点：
1. 消费确认 ACK
2. 消息幂等
3. 顺序消费
4. 可视化管理页
5. 消费者组
6. 多 Topic 支持
7. 消息持久化落库
8. 消息事务

核心设计：
- Redis List：存储普通待消费消息
- Redis ZSet：存储延迟消息，score 为到期时间戳
- Redis Hash / String JSON：存储消息内容和状态
- Redis List：存储死信消息
- ThreadPoolExecutor：异步消费消息
- @Scheduled：定时扫描到期延迟消息

消息状态：
PENDING、DELAYED、READY、CONSUMING、SUCCESS、RETRY、DEAD

REST API：
1. POST /api/messages/send
   发送普通消息

2. POST /api/messages/send-delay
   发送延迟消息

3. GET /api/messages/{messageId}
   查询消息状态

4. GET /api/messages/dead
   查看死信队列

要求：
- 先做 MVP，不要过度设计
- 每一步都必须能运行
- 每次只实现一个小功能
- 不要一次性生成所有代码
- 不要引入真正的 MQ 中间件
- 写代码前先说明要创建或修改哪些文件
- 给出完整代码，不要省略 import
- 写完后说明如何运行和测试
- 测试方式优先给 curl 示例
- 报错时只做最小必要修改，不要推倒重写
-每一步编码结束后都需要提交GitHub仓库

建议阶段：
1. 搭建 Spring Boot 项目，连接 Redis
2. 定义消息模型和状态枚举
3. 实现普通消息发送
4. 实现延迟消息发送
5. 实现消息查询接口
6. 实现消费者自动消费
7. 实现失败重试
8. 实现死信队列
9. 补充 README、接口文档和简历亮点

现在请先不要写代码。
请先输出：
1. 项目理解
2. MVP 范围
3. Redis 数据结构设计
4. 消息状态流转
5. 项目目录结构
6. 分阶段开发计划
7. 第一阶段任务