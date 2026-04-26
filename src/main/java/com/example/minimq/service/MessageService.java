package com.example.minimq.service;

import com.example.minimq.constant.RedisKeyConstants;
import com.example.minimq.dto.MessageResponse;
import com.example.minimq.dto.SendDelayMessageRequest;
import com.example.minimq.dto.SendMessageRequest;
import com.example.minimq.model.MessageEntity;
import com.example.minimq.model.MessageStatus;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.ArrayList;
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

    private final RedisTemplate<String, String> redisTemplate;
    private final ObjectMapper objectMapper;

    public MessageService(RedisTemplate<String, String> redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    /**
     * 发送普通消息。
     * 核心动作只有两步：先保存消息明细，再把 messageId 推入待消费队列。
     */
    public MessageResponse sendMessage(SendMessageRequest request) {
        String messageId = UUID.randomUUID().toString();
        long now = Instant.now().toEpochMilli();

        MessageEntity messageEntity = MessageEntity.newReadyMessage(
                messageId,
                request.getPayload(),
                request.getMaxRetryCount(),
                now
        );

        saveMessage(messageEntity);
        pushReadyMessage(messageId);

        return toMessageResponse(messageEntity);
    }

    /**
     * 发送延迟消息。
     * 这一阶段只负责入延迟队列，不负责扫描到期消息。
     */
    public MessageResponse sendDelayMessage(SendDelayMessageRequest request) {
        String messageId = UUID.randomUUID().toString();
        long now = Instant.now().toEpochMilli();
        long executeTime = now + request.getDelayMillis();

        MessageEntity messageEntity = MessageEntity.newDelayedMessage(
                messageId,
                request.getPayload(),
                request.getMaxRetryCount(),
                now,
                executeTime
        );

        saveMessage(messageEntity);
        redisTemplate.opsForZSet().add(
                RedisKeyConstants.DELAY_QUEUE_KEY,
                messageId,
                executeTime
        );

        return toMessageResponse(messageEntity);
    }

    /**
     * 根据 messageId 查询消息详情。
     * 当前直接读取 Redis 中保存的消息 JSON。
     */
    public MessageResponse getMessage(String messageId) {
        return toMessageResponse(getMessageEntity(messageId));
    }

    /**
     * 查询死信列表。
     * 这里先按进入死信队列的顺序返回全部消息，MVP 阶段不做分页。
     */
    public List<MessageResponse> getDeadMessages() {
        List<String> deadMessageIds = redisTemplate.opsForList().range(RedisKeyConstants.DEAD_QUEUE_KEY, 0, -1);
        List<MessageResponse> deadMessages = new ArrayList<>();

        if (deadMessageIds == null || deadMessageIds.isEmpty()) {
            return deadMessages;
        }

        for (String messageId : deadMessageIds) {
            deadMessages.add(toMessageResponse(getMessageEntity(messageId)));
        }

        return deadMessages;
    }

    /**
     * 查询到期的延迟消息。
     * 每次限制最多取一批，避免单次扫描过大。
     */
    public Set<String> findDueDelayMessageIds(long now, long limit) {
        return redisTemplate.opsForZSet().rangeByScore(
                RedisKeyConstants.DELAY_QUEUE_KEY,
                0,
                now,
                0,
                limit
        );
    }

    /**
     * 将延迟消息转成可消费消息。
     * 只有成功从 ZSet 删除，才推进 ready 队列，避免重复推进。
     */
    public void moveDelayMessageToReady(String messageId) {
        Long removed = redisTemplate.opsForZSet().remove(RedisKeyConstants.DELAY_QUEUE_KEY, messageId);
        if (removed == null || removed == 0L) {
            return;
        }

        MessageEntity messageEntity = getMessageEntity(messageId);
        messageEntity.setStatus(MessageStatus.READY);
        messageEntity.setUpdateTime(Instant.now().toEpochMilli());
        saveMessage(messageEntity);
        pushReadyMessage(messageId);
    }

    /**
     * 从待消费队列中取一条消息 ID。
     * 当前采用非阻塞轮询，后续如果需要再改成阻塞式消费。
     */
    public String pollReadyMessageId() {
        return redisTemplate.opsForList().leftPop(RedisKeyConstants.READY_QUEUE_KEY);
    }

    /**
     * 将消息状态更新为消费中。
     */
    public MessageEntity markMessageConsuming(String messageId) {
        MessageEntity messageEntity = getMessageEntity(messageId);
        messageEntity.setStatus(MessageStatus.CONSUMING);
        messageEntity.setUpdateTime(Instant.now().toEpochMilli());
        saveMessage(messageEntity);
        return messageEntity;
    }

    /**
     * 消费成功后更新状态。
     */
    public void markMessageSuccess(String messageId) {
        MessageEntity messageEntity = getMessageEntity(messageId);
        messageEntity.setStatus(MessageStatus.SUCCESS);
        messageEntity.setUpdateTime(Instant.now().toEpochMilli());
        messageEntity.setLastError(null);
        saveMessage(messageEntity);
    }

    /**
     * 记录一次消费失败并决定后续去向。
     * 未超过最大次数时重新入 ready 队列；超过最大次数时进入死信队列。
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
            // 重新投回 ready 队列前，把状态改回 READY，便于查询时看到下一次可消费状态。
            messageEntity.setStatus(MessageStatus.READY);
            messageEntity.setUpdateTime(Instant.now().toEpochMilli());
            saveMessage(messageEntity);
            pushReadyMessage(messageId);
            return;
        }

        moveMessageToDead(messageEntity);
    }

    /**
     * 第七阶段使用一个简单规则模拟消费失败：
     * payload 包含 FAIL 时，认为本次消费失败。
     */
    public boolean shouldSimulateFailure(MessageEntity messageEntity) {
        if (messageEntity.getPayload() == null) {
            return false;
        }

        return messageEntity.getPayload().toUpperCase(Locale.ROOT).contains("FAIL");
    }

    /**
     * 读取单条消息实体。
     */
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

    /**
     * 将消息整体序列化为 JSON，便于后续直接按 messageId 查询。
     */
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
     * 超过最大重试次数后，将消息转入死信队列。
     */
    private void moveMessageToDead(MessageEntity messageEntity) {
        messageEntity.setStatus(MessageStatus.DEAD);
        messageEntity.setUpdateTime(Instant.now().toEpochMilli());
        saveMessage(messageEntity);
        redisTemplate.opsForList().rightPush(RedisKeyConstants.DEAD_QUEUE_KEY, messageEntity.getId());
    }

    private void pushReadyMessage(String messageId) {
        redisTemplate.opsForList().rightPush(RedisKeyConstants.READY_QUEUE_KEY, messageId);
    }

    private MessageResponse toMessageResponse(MessageEntity messageEntity) {
        return new MessageResponse(
                messageEntity.getId(),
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
