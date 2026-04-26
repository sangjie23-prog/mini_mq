package com.example.minimq.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

/**
 * 普通消息发送请求。
 * 第三阶段和后续重试逻辑都会复用这个请求结构。
 */
public class SendMessageRequest {

    @NotBlank(message = "payload must not be blank")
    private String payload;

    /**
     * 默认最多重试 3 次，避免调用方每次都显式传参。
     */
    @Min(value = 0, message = "maxRetryCount must be greater than or equal to 0")
    private Integer maxRetryCount = 3;

    public SendMessageRequest() {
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
