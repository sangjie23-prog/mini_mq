package com.example.minimq.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.UUID;

public class Message implements Serializable {

    private static final long serialVersionUID = 1L;

    private String messageId;

    private String content;

    private MessageStatus status;

    private Integer retryCount;

    private Integer maxRetryCount;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    private Long delayTime;

    public Message() {
    }

    public Message(String messageId, String content, MessageStatus status, Integer retryCount,
                   Integer maxRetryCount, LocalDateTime createTime, LocalDateTime updateTime, Long delayTime) {
        this.messageId = messageId;
        this.content = content;
        this.status = status;
        this.retryCount = retryCount;
        this.maxRetryCount = maxRetryCount;
        this.createTime = createTime;
        this.updateTime = updateTime;
        this.delayTime = delayTime;
    }

    public static Message of(String content, Long delayTime) {
        Message message = new Message();
        message.setMessageId(UUID.randomUUID().toString().replace("-", ""));
        message.setContent(content);
        message.setStatus(delayTime != null && delayTime > 0 ? MessageStatus.DELAYED : MessageStatus.PENDING);
        message.setRetryCount(0);
        message.setMaxRetryCount(3);
        message.setCreateTime(LocalDateTime.now());
        message.setUpdateTime(LocalDateTime.now());
        message.setDelayTime(delayTime);
        return message;
    }

    public void incrementRetryCount() {
        this.retryCount = (this.retryCount == null ? 0 : this.retryCount) + 1;
        this.updateTime = LocalDateTime.now();
    }

    public boolean canRetry() {
        return this.retryCount < this.maxRetryCount;
    }

    public boolean isDelayedMessage() {
        return this.delayTime != null && this.delayTime > 0;
    }

    public String getMessageId() {
        return messageId;
    }

    public void setMessageId(String messageId) {
        this.messageId = messageId;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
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

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }

    public Long getDelayTime() {
        return delayTime;
    }

    public void setDelayTime(Long delayTime) {
        this.delayTime = delayTime;
    }
}
