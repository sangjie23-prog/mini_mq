package com.example.minimq.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

/**
 * 普通消息发送请求。
 */
public class SendMessageRequest {

    /**
     * 默认 Topic，兼容之前未显式传 Topic 的调用方式。
     */
    @NotBlank(message = "topic must not be blank")
    private String topic = "default";

    @NotBlank(message = "payload must not be blank")
    private String payload;

    /**
     * 默认最多重试 3 次。
     */
    @Min(value = 0, message = "maxRetryCount must be greater than or equal to 0")
    private Integer maxRetryCount = 3;

    public SendMessageRequest() {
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

    public Integer getMaxRetryCount() {
        return maxRetryCount;
    }

    public void setMaxRetryCount(Integer maxRetryCount) {
        this.maxRetryCount = maxRetryCount;
    }
}
