package com.example.minimq.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

/**
 * 延迟消息发送请求。
 */
public class SendDelayMessageRequest {

    /**
     * 默认 Topic，兼容之前未显式传 Topic 的调用方式。
     */
    @NotBlank(message = "topic must not be blank")
    private String topic = "default";

    @NotBlank(message = "payload must not be blank")
    private String payload;

    @Min(value = 0, message = "maxRetryCount must be greater than or equal to 0")
    private Integer maxRetryCount = 3;

    /**
     * 延迟毫秒数，必须大于 0。
     */
    @Min(value = 1, message = "delayMillis must be greater than 0")
    private Long delayMillis;

    public SendDelayMessageRequest() {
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

    public Long getDelayMillis() {
        return delayMillis;
    }

    public void setDelayMillis(Long delayMillis) {
        this.delayMillis = delayMillis;
    }
}
