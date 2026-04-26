package com.example.minimq.scheduler;

import com.example.minimq.model.Message;
import com.example.minimq.model.MessageStatus;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class DelayedMessageScheduler {

    private static final Logger log = LoggerFactory.getLogger(DelayedMessageScheduler.class);

    private static final String DELAYED_QUEUE_KEY = "mq:queue:delayed";
    private static final String READY_QUEUE_KEY = "mq:queue:ready";
    private static final String MSG_DETAIL_KEY_PREFIX = "mq:msg:";

    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper;

    public DelayedMessageScheduler(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    /**
     * 每秒扫描一次延迟队列，将已到期的消息转移到就绪队列
     */
    @Scheduled(fixedRate = 1000)
    public void scanDelayedMessages() {
        long now = System.currentTimeMillis();

        // 查询 score <= 当前时间 的消息（即到期的消息）
        Set<Object> dueMessages = redisTemplate.opsForZSet().rangeByScore(DELAYED_QUEUE_KEY, 0, now);

        if (dueMessages != null && !dueMessages.isEmpty()) {
            for (Object messageJson : dueMessages) {
                try {
                    Message message = parseMessage(messageJson);
                    if (message != null) {
                        // 将消息状态更新为 READY
                        message.setStatus(MessageStatus.READY);
                        String updatedJson = objectMapper.writeValueAsString(message);

                        // 从延迟队列中移除
                        redisTemplate.opsForZSet().remove(DELAYED_QUEUE_KEY, messageJson);

                        // 加入就绪队列
                        redisTemplate.opsForList().rightPush(READY_QUEUE_KEY, updatedJson);

                        // 更新消息详情
                        redisTemplate.opsForHash().put(MSG_DETAIL_KEY_PREFIX + message.getMessageId(), "data", updatedJson);

                        log.info("延迟消息已到期，转入就绪队列: messageId={}, content={}", message.getMessageId(), message.getContent());
                    }
                } catch (Exception e) {
                    log.error("处理到期延迟消息失败: {}", e.getMessage(), e);
                }
            }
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
