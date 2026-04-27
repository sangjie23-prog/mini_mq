package com.example.minimq.dto;

import com.example.minimq.model.MessageStatus;

/**
 * 消息返回体。
 */
public class MessageResponse {

    private String messageId;

    /**
     * 返回消息所属 Topic，便于验证队列隔离是否生效。
     */
    private String topic;

    private MessageStatus status;

    private String payload;

    private Integer retryCount;

    private Integer maxRetryCount;

    private Long createTime;

    private Long executeTime;

    private String lastError;

    public MessageResponse() {
    }

    public MessageResponse(String messageId, String topic, MessageStatus status, String payload,
                           Integer retryCount, Integer maxRetryCount,
                           Long createTime, Long executeTime, String lastError) {
        this.messageId = messageId;
        this.topic = topic;
        this.status = status;
        this.payload = payload;
        this.retryCount = retryCount;
        this.maxRetryCount = maxRetryCount;
        this.createTime = createTime;
        this.executeTime = executeTime;
        this.lastError = lastError;
    }

    public String getMessageId() {
        return messageId;
    }

    public void setMessageId(String messageId) {
        this.messageId = messageId;
    }

    public String getTopic() {
        return topic;
    }

    public void setTopic(String topic) {
        this.topic = topic;
    }

    public MessageStatus getStatus() {
        return status;
    }

    public void setStatus(MessageStatus status) {
        this.status = status;
    }

    public String getPayload() {
        return payload;
    }

    public void setPayload(String payload) {
        this.payload = payload;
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
