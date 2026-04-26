package com.example.minimq.service;

import com.example.minimq.model.Message;
import com.example.minimq.model.MessageStatus;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class MessageService {

    private static final Logger log = LoggerFactory.getLogger(MessageService.class);

    private static final String READY_QUEUE_KEY = "mq:queue:ready";
    private static final String DELAYED_QUEUE_KEY = "mq:queue:delayed";
    private static final String DEAD_QUEUE_KEY = "mq:queue:dead";
    private static final String MSG_DETAIL_KEY_PREFIX = "mq:msg:";

    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper;

    public MessageService(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    public Message sendNormalMessage(String content) {
        Message message = Message.of(content, null);
        message.setStatus(MessageStatus.READY);

        try {
            String messageJson = objectMapper.writeValueAsString(message);

            redisTemplate.opsForList().rightPush(READY_QUEUE_KEY, messageJson);
            redisTemplate.opsForHash().put(MSG_DETAIL_KEY_PREFIX + message.getMessageId(), "data", messageJson);

            log.info("发送普通消息成功: messageId={}, content={}", message.getMessageId(), content);
        } catch (JsonProcessingException e) {
            log.error("消息序列化失败: {}", e.getMessage(), e);
            throw new RuntimeException("消息序列化失败", e);
        }

        return message;
    }

    public Message sendDelayMessage(String content, Long delaySeconds) {
        long delayMillis = delaySeconds * 1000;
        Message message = Message.of(content, delayMillis);

        long executeTime = System.currentTimeMillis() + delayMillis;

        try {
            String messageJson = objectMapper.writeValueAsString(message);

            redisTemplate.opsForZSet().add(DELAYED_QUEUE_KEY, messageJson, executeTime);
            redisTemplate.opsForHash().put(MSG_DETAIL_KEY_PREFIX + message.getMessageId(), "data", messageJson);

            log.info("发送延迟消息成功: messageId={}, content={}, delaySeconds={}, executeTime={}",
                    message.getMessageId(), content, delaySeconds, executeTime);
        } catch (JsonProcessingException e) {
            log.error("消息序列化失败: {}", e.getMessage(), e);
            throw new RuntimeException("消息序列化失败", e);
        }

        return message;
    }

    public Message getMessageById(String messageId) {
        String key = MSG_DETAIL_KEY_PREFIX + messageId;
        Object data = redisTemplate.opsForHash().get(key, "data");

        if (data == null) {
            return null;
        }

        try {
            if (data instanceof String) {
                return objectMapper.readValue((String) data, Message.class);
            }
            return objectMapper.readValue(objectMapper.writeValueAsString(data), Message.class);
        } catch (JsonProcessingException e) {
            log.error("消息反序列化失败: {}", e.getMessage(), e);
            return null;
        }
    }

    public List<Message> getDeadMessages() {
        Long size = redisTemplate.opsForList().size(DEAD_QUEUE_KEY);
        if (size == null || size == 0) {
            return new ArrayList<>();
        }

        List<Object> messageJsons = redisTemplate.opsForList().range(DEAD_QUEUE_KEY, 0, size - 1);
        List<Message> deadMessages = new ArrayList<>();

        if (messageJsons != null) {
            for (Object messageJson : messageJsons) {
                try {
                    Message message = parseMessage(messageJson);
                    if (message != null) {
                        deadMessages.add(message);
                    }
                } catch (Exception e) {
                    log.error("解析死信消息失败: {}", e.getMessage(), e);
                }
            }
        }

        return deadMessages;
    }

    private Message parseMessage(Object messageJson) {
        try {
            if (messageJson instanceof String) {
                return objectMapper.readValue((String) messageJson, Message.class);
            }
            return objectMapper.readValue(objectMapper.writeValueAsString(messageJson), Message.class);
        } catch (JsonProcessingException e) {
            log.error("解析消息失败: {}", e.getMessage(), e);
            return null;
        }
    }
}
