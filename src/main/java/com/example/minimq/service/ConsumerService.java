package com.example.minimq.service;

import com.example.minimq.model.Message;
import com.example.minimq.model.MessageStatus;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.util.concurrent.ThreadPoolExecutor;

@Service
public class ConsumerService {

    private static final Logger log = LoggerFactory.getLogger(ConsumerService.class);

    private static final String READY_QUEUE_KEY = "mq:queue:ready";
    private static final String DEAD_QUEUE_KEY = "mq:queue:dead";
    private static final String MSG_DETAIL_KEY_PREFIX = "mq:msg:";

    private final RedisTemplate<String, Object> redisTemplate;
    private final ThreadPoolExecutor threadPoolExecutor;
    private final ObjectMapper objectMapper;

    public ConsumerService(RedisTemplate<String, Object> redisTemplate, ThreadPoolExecutor messageConsumerThreadPool) {
        this.redisTemplate = redisTemplate;
        this.threadPoolExecutor = messageConsumerThreadPool;
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    /**
     * 应用启动后自动开启消费线程
     */
    @PostConstruct
    public void startConsuming() {
        // 提交一个持续运行的任务到线程池
        threadPoolExecutor.submit(this::pollAndConsume);
        log.info("消息消费者已启动");
    }

    /**
     * 轮询消费消息
     */
    private void pollAndConsume() {
        while (!Thread.currentThread().isInterrupted()) {
            try {
                // 从队列左侧弹出消息（阻塞式，超时 1 秒）
                Object messageJson = redisTemplate.opsForList().leftPop(READY_QUEUE_KEY);

                if (messageJson != null) {
                    Message message = parseMessage(messageJson);
                    if (message != null) {
                        consumeMessage(message);
                    }
                } else {
                    // 队列为空，休眠后继续轮询
                    Thread.sleep(1000);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.warn("消费线程被中断");
            } catch (Exception e) {
                log.error("消费消息异常: {}", e.getMessage(), e);
            }
        }
    }

    /**
     * 消费单条消息
     */
    private void consumeMessage(Message message) {
        log.info("开始消费消息: messageId={}, content={}", message.getMessageId(), message.getContent());

        // 更新消息状态为 CONSUMING
        updateMessageStatus(message, MessageStatus.CONSUMING);

        try {
            // 模拟业务处理（此处可扩展为真实的业务逻辑）
            processMessage(message);

            // 消费成功，更新状态为 SUCCESS
            updateMessageStatus(message, MessageStatus.SUCCESS);
            log.info("消息消费成功: messageId={}", message.getMessageId());

        } catch (Exception e) {
            log.error("消息消费失败: messageId={}, error={}", message.getMessageId(), e.getMessage());
            // 消费失败，处理重试逻辑
            handleConsumeFailure(message);
        }
    }

    /**
     * 处理消息消费失败的情况
     */
    private void handleConsumeFailure(Message message) {
        message.incrementRetryCount();

        if (message.canRetry()) {
            // 还可以重试，重新入队
            log.info("消息将重试: messageId={}, retryCount={}", message.getMessageId(), message.getRetryCount());
            try {
                String messageJson = objectMapper.writeValueAsString(message);
                redisTemplate.opsForList().rightPush(READY_QUEUE_KEY, messageJson);
                updateMessageStatus(message, MessageStatus.READY);
            } catch (Exception e) {
                log.error("重试入队失败: {}", e.getMessage(), e);
            }
        } else {
            // 超过最大重试次数，进入死信队列
            log.warn("消息进入死信队列: messageId={}, retryCount={}", message.getMessageId(), message.getRetryCount());
            updateMessageStatus(message, MessageStatus.DEAD);
            try {
                String messageJson = objectMapper.writeValueAsString(message);
                redisTemplate.opsForList().rightPush(DEAD_QUEUE_KEY, messageJson);
            } catch (Exception e) {
                log.error("死信入队失败: {}", e.getMessage(), e);
            }
        }
    }

    /**
     * 模拟消息处理逻辑
     * 此处可以替换为真实的业务处理代码
     */
    private void processMessage(Message message) {
        // TODO: 这里替换为真实的业务处理逻辑
        log.info("处理消息内容: {}", message.getContent());
    }

    /**
     * 更新消息状态到 Redis
     */
    private void updateMessageStatus(Message message, MessageStatus newStatus) {
        message.setStatus(newStatus);
        try {
            String messageJson = objectMapper.writeValueAsString(message);
            redisTemplate.opsForHash().put(MSG_DETAIL_KEY_PREFIX + message.getMessageId(), "data", messageJson);
        } catch (Exception e) {
            log.error("更新消息状态失败: {}", e.getMessage(), e);
        }
    }

    /**
     * 解析 JSON 为 Message 对象
     */
    private Message parseMessage(Object messageJson) {
        try {
            if (messageJson instanceof String) {
                return objectMapper.readValue((String) messageJson, Message.class);
            }
            return objectMapper.readValue(objectMapper.writeValueAsString(messageJson), Message.class);
        } catch (Exception e) {
            log.error("解析消息失败: {}", e.getMessage(), e);
            return null;
        }
    }
}
