package com.example.minimq.dto;

import com.example.minimq.model.MessageStatus;

/**
 * 消息返回体。
 * 发送接口和查询接口都复用这一个结构，保持返回格式一致。
 */
public class MessageResponse {

    private String messageId;

    private MessageStatus status;

    private String payload;

    private Integer retryCount;

    private Integer maxRetryCount;

    private Long createTime;

    /**
     * 普通消息为空，延迟消息返回计划执行时间。
     */
    private Long executeTime;

    /**
     * 最近一次失败原因，查询接口会直接返回。
     */
    private String lastError;

    public MessageResponse() {
    }

    public MessageResponse(String messageId, MessageStatus status, String payload,
                           Integer retryCount, Integer maxRetryCount,
                           Long createTime, Long executeTime, String lastError) {
        this.messageId = messageId;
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
