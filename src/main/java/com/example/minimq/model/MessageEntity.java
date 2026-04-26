package com.example.minimq.model;

/**
 * MVP 阶段的消息实体。
 * 先直接承载消息内容、状态和重试信息，避免过早拆分。
 */
public class MessageEntity {

    /**
     * 消息唯一标识，后续用于查询、入队和状态跟踪。
     */
    private String id;

    /**
     * 这里先用字符串承载业务消息体，MVP 更容易调试。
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
     * 消息创建时间，单位毫秒时间戳。
     */
    private Long createTime;

    /**
     * 最后一次更新时间，单位毫秒时间戳。
     */
    private Long updateTime;

    /**
     * 计划执行时间。
     * 普通消息可为空，延迟消息则用于写入 Redis ZSet 的 score。
     */
    private Long executeTime;

    /**
     * 最近一次消费失败原因，便于排查重试和死信问题。
     */
    private String lastError;

    public MessageEntity() {
    }

    public MessageEntity(String id, String payload, MessageStatus status, Integer retryCount,
                         Integer maxRetryCount, Long createTime, Long updateTime,
                         Long executeTime, String lastError) {
        this.id = id;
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
     * 创建普通消息的基础对象。
     */
    public static MessageEntity newReadyMessage(String id, String payload, Integer maxRetryCount, Long now) {
        return new MessageEntity(
                id,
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
     * 创建延迟消息的基础对象。
     */
    public static MessageEntity newDelayedMessage(String id, String payload, Integer maxRetryCount,
                                                  Long now, Long executeTime) {
        return new MessageEntity(
                id,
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
