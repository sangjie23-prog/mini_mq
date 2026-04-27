package com.example.minimq.model;

/**
 * 当前阶段的消息实体。
 * 在原有模型上增加 topic 字段，用于隔离不同业务队列。
 */
public class MessageEntity {

    /**
     * 消息唯一标识。
     */
    private String id;

    /**
     * 消息所属 Topic。
     */
    private String topic;

    /**
     * 业务消息体。
     */
    private String payload;

    /**
     * 当前消息状态。
     */
    private MessageStatus status;

    /**
     * 当前已重试次数。
     */
    private Integer retryCount;

    /**
     * 最大允许重试次数。
     */
    private Integer maxRetryCount;

    /**
     * 创建时间，单位毫秒时间戳。
     */
    private Long createTime;

    /**
     * 最后更新时间，单位毫秒时间戳。
     */
    private Long updateTime;

    /**
     * 计划执行时间。
     * 普通消息可为空，延迟消息写入 ZSet 时会用到这个值。
     */
    private Long executeTime;

    /**
     * 最近一次消费失败原因。
     */
    private String lastError;

    public MessageEntity() {
    }

    public MessageEntity(String id, String topic, String payload, MessageStatus status, Integer retryCount,
                         Integer maxRetryCount, Long createTime, Long updateTime,
                         Long executeTime, String lastError) {
        this.id = id;
        this.topic = topic;
        this.payload = payload;
        this.status = status;
        this.retryCount = retryCount;
        this.maxRetryCount = maxRetryCount;
        this.createTime = createTime;
        this.updateTime = updateTime;
        this.executeTime = executeTime;
        this.lastError = lastError;
    }

    /**
     * 创建普通消息。
     */
    public static MessageEntity newReadyMessage(String id, String topic, String payload,
                                                Integer maxRetryCount, Long now) {
        return new MessageEntity(
                id,
                topic,
                payload,
                MessageStatus.READY,
                0,
                maxRetryCount,
                now,
                now,
                null,
                null
        );
    }

    /**
     * 创建延迟消息。
     */
    public static MessageEntity newDelayedMessage(String id, String topic, String payload,
                                                  Integer maxRetryCount, Long now, Long executeTime) {
        return new MessageEntity(
                id,
                topic,
                payload,
                MessageStatus.DELAYED,
                0,
                maxRetryCount,
                now,
                now,
                executeTime,
                null
        );
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTopic() {
        return topic;
    }

    public void setTopic(String topic) {
        this.topic = topic;
    }

    public String getPayload() {
        return payload;
    }

    public void setPayload(String payload) {
        this.payload = payload;
    }

    public MessageStatus getStatus() {
        return status;
    }

    public void setStatus(MessageStatus status) {
        this.status = status;
    }

    public Integer getRetryCount() {
        return retryCount;
    }

    public void setRetryCount(Integer retryCount) {
        this.retryCount = retryCount;
    }

    public Integer getMaxRetryCount() {
        return maxRetryCount;
    }

    public void setMaxRetryCount(Integer maxRetryCount) {
        this.maxRetryCount = maxRetryCount;
    }

    public Long getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Long createTime) {
        this.createTime = createTime;
    }

    public Long getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(Long updateTime) {
        this.updateTime = updateTime;
    }

    public Long getExecuteTime() {
        return executeTime;
    }

    public void setExecuteTime(Long executeTime) {
        this.executeTime = executeTime;
    }

    public String getLastError() {
        return lastError;
    }

    public void setLastError(String lastError) {
        this.lastError = lastError;
    }
}
