package com.example.minimq.model;

public enum MessageStatus {
    PENDING("消息已创建，未入队"),
    DELAYED("延迟消息，未到期"),
    READY("消息已就绪，等待消费"),
    CONSUMING("消息正在被消费"),
    SUCCESS("消费成功"),
    RETRY("消费失败，等待重试"),
    DEAD("超过最大重试次数，进入死信队列");

    private final String description;

    MessageStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
