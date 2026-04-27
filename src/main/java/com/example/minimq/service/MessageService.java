package com.example.minimq.service;

import com.example.minimq.constant.RedisKeyConstants;
import com.example.minimq.dto.MessageResponse;
import com.example.minimq.dto.SendDelayMessageRequest;
import com.example.minimq.dto.SendMessageRequest;
import com.example.minimq.model.MessageEntity;
import com.example.minimq.model.MessageStatus;
import com.example.minimq.support.QueueKeyBuilder;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MessageService {

    private static final String DEFAULT_TOPIC = "default";

    private final RedisTemplate<String, String> redisTemplate;
    private final ObjectMapper objectMapper;

    public MessageService(RedisTemplate<String, String> redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    /**
     * 发送普通消息。
     * Topic 会参与 Redis 队列路由，实现业务隔离。
     */
    public MessageResponse sendMessage(SendMessageRequest request) {
        String topic = normalizeTopic(request.getTopic());
        String messageId = UUID.randomUUID().toString();
        long now = Instant.now().toEpochMilli();

        MessageEntity messageEntity = MessageEntity.newReadyMessage(
                messageId,
                topic,
                request.getPayload(),
                request.getMaxRetryCount(),
                now
        );

        registerTopic(topic);
        saveMessage(messageEntity);
        pushReadyMessage(topic, messageId);

        return toMessageResponse(messageEntity);
    }

    /**
     * 发送延迟消息。
     * 延迟队列也按 Topic 隔离。
     */
    public MessageResponse sendDelayMessage(SendDelayMessageRequest request) {
        String topic = normalizeTopic(request.getTopic());
        String messageId = UUID.randomUUID().toString();
        long now = Instant.now().toEpochMilli();
        long executeTime = now + request.getDelayMillis();

        MessageEntity messageEntity = MessageEntity.newDelayedMessage(
                messageId,
                topic,
                request.getPayload(),
                request.getMaxRetryCount(),
                now,
                executeTime
        );

        registerTopic(topic);
        saveMessage(messageEntity);
        redisTemplate.opsForZSet().add(
                QueueKeyBuilder.buildDelayQueueKey(topic),
                messageId,
                executeTime
        );

        return toMessageResponse(messageEntity);
    }

    public MessageResponse getMessage(String messageId) {
        return toMessageResponse(getMessageEntity(messageId));
    }

    /**
     * 聚合所有 Topic 下的死信消息。
     * 先保持接口兼容，后续如果需要可以再加按 Topic 过滤。
     */
    public List<MessageResponse> getDeadMessages() {
        List<MessageResponse> deadMessages = new ArrayList<>();

        for (String topic : getTopics()) {
            List<String> deadMessageIds = redisTemplate.opsForList().range(
                    QueueKeyBuilder.buildDeadQueueKey(topic),
                    0,
                    -1
            );
            if (deadMessageIds == null || deadMessageIds.isEmpty()) {
                continue;
            }

            for (String messageId : deadMessageIds) {
                deadMessages.add(toMessageResponse(getMessageEntity(messageId)));
            }
        }

        return deadMessages;
    }

    /**
     * 查询指定 Topic 下到期的延迟消息。
     */
    public Set<String> findDueDelayMessageIds(String topic, long now, long limit) {
        return redisTemplate.opsForZSet().rangeByScore(
                QueueKeyBuilder.buildDelayQueueKey(topic),
                0,
                now,
                0,
                limit
        );
    }

    /**
     * 将指定 Topic 下的延迟消息转成可消费消息。
     */
    public void moveDelayMessageToReady(String topic, String messageId) {
        Long removed = redisTemplate.opsForZSet().remove(QueueKeyBuilder.buildDelayQueueKey(topic), messageId);
        if (removed == null || removed == 0L) {
            return;
        }

        MessageEntity messageEntity = getMessageEntity(messageId);
        messageEntity.setStatus(MessageStatus.READY);
        messageEntity.setUpdateTime(Instant.now().toEpochMilli());
        saveMessage(messageEntity);
        pushReadyMessage(messageEntity.getTopic(), messageId);
    }

    /**
     * 从指定 Topic 的待消费队列中取一条消息。
     */
    public String pollReadyMessageId(String topic) {
        return redisTemplate.opsForList().leftPop(QueueKeyBuilder.buildReadyQueueKey(topic));
    }

    public MessageEntity markMessageConsuming(String messageId) {
        MessageEntity messageEntity = getMessageEntity(messageId);
        messageEntity.setStatus(MessageStatus.CONSUMING);
        messageEntity.setUpdateTime(Instant.now().toEpochMilli());
        saveMessage(messageEntity);
        return messageEntity;
    }

    public void markMessageSuccess(String messageId) {
        MessageEntity messageEntity = getMessageEntity(messageId);
        messageEntity.setStatus(MessageStatus.SUCCESS);
        messageEntity.setUpdateTime(Instant.now().toEpochMilli());
        messageEntity.setLastError(null);
        saveMessage(messageEntity);
    }

    /**
     * 记录失败并根据 Topic 决定回投到哪个 ready 队列或死信队列。
     */
    public void markMessageRetry(String messageId, String errorMessage) {
        MessageEntity messageEntity = getMessageEntity(messageId);
        int nextRetryCount = messageEntity.getRetryCount() + 1;

        messageEntity.setRetryCount(nextRetryCount);
        messageEntity.setStatus(MessageStatus.RETRY);
        messageEntity.setUpdateTime(Instant.now().toEpochMilli());
        messageEntity.setLastError(errorMessage);
        saveMessage(messageEntity);

        if (nextRetryCount <= messageEntity.getMaxRetryCount()) {
            // 回投前把状态改回 READY，便于查询时看出它已重新进入待消费队列。
            messageEntity.setStatus(MessageStatus.READY);
            messageEntity.setUpdateTime(Instant.now().toEpochMilli());
            saveMessage(messageEntity);
            pushReadyMessage(messageEntity.getTopic(), messageId);
            return;
        }

        moveMessageToDead(messageEntity);
    }

    public boolean shouldSimulateFailure(MessageEntity messageEntity) {
        if (messageEntity.getPayload() == null) {
            return false;
        }
        return messageEntity.getPayload().toUpperCase(Locale.ROOT).contains("FAIL");
    }

    public MessageEntity getMessageEntity(String messageId) {
        String messageKey = RedisKeyConstants.buildMessageKey(messageId);
        String messageJson = redisTemplate.opsForValue().get(messageKey);

        if (messageJson == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "message not found");
        }

        try {
            return objectMapper.readValue(messageJson, MessageEntity.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("failed to deserialize message", e);
        }
    }

    public void saveMessage(MessageEntity messageEntity) {
        try {
            String messageKey = RedisKeyConstants.buildMessageKey(messageEntity.getId());
            String messageJson = objectMapper.writeValueAsString(messageEntity);
            redisTemplate.opsForValue().set(messageKey, messageJson);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("failed to serialize message", e);
        }
    }

    /**
     * 返回当前系统中出现过的 Topic。
     * 为了兼容老数据，如果集合为空，会至少回退到 default Topic。
     */
    public Set<String> getTopics() {
        Set<String> topics = redisTemplate.opsForSet().members(RedisKeyConstants.TOPIC_SET_KEY);
        if (topics == null || topics.isEmpty()) {
            Set<String> defaultTopics = new LinkedHashSet<>();
            defaultTopics.add(DEFAULT_TOPIC);
            return defaultTopics;
        }
        return topics;
    }

    /**
     * 记录当前 Topic，供调度器和消费者轮询。
     */
    public void registerTopic(String topic) {
        redisTemplate.opsForSet().add(RedisKeyConstants.TOPIC_SET_KEY, topic);
    }

    private void moveMessageToDead(MessageEntity messageEntity) {
        messageEntity.setStatus(MessageStatus.DEAD);
        messageEntity.setUpdateTime(Instant.now().toEpochMilli());
        saveMessage(messageEntity);
        redisTemplate.opsForList().rightPush(
                QueueKeyBuilder.buildDeadQueueKey(messageEntity.getTopic()),
                messageEntity.getId()
        );
    }

    private void pushReadyMessage(String topic, String messageId) {
        redisTemplate.opsForList().rightPush(QueueKeyBuilder.buildReadyQueueKey(topic), messageId);
    }

    private String normalizeTopic(String topic) {
        if (topic == null || topic.isBlank()) {
            return DEFAULT_TOPIC;
        }
        return topic.trim();
    }

    private MessageResponse toMessageResponse(MessageEntity messageEntity) {
        return new MessageResponse(
                messageEntity.getId(),
                messageEntity.getTopic(),
                messageEntity.getStatus(),
                messageEntity.getPayload(),
                messageEntity.getRetryCount(),
                messageEntity.getMaxRetryCount(),
                messageEntity.getCreateTime(),
                messageEntity.getExecuteTime(),
                messageEntity.getLastError()
        );
    }
}
