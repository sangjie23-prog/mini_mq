package com.example.minimq.constant;

/**
 * Redis key 先集中管理，避免后续发送、消费、重试代码里散落硬编码。
 */
public final class RedisKeyConstants {

    private RedisKeyConstants() {
    }

    public static final String READY_QUEUE_KEY = "mini-mq:queue:ready";

    public static final String DELAY_QUEUE_KEY = "mini-mq:queue:delay";

    public static final String DEAD_QUEUE_KEY = "mini-mq:queue:dead";

    public static final String MESSAGE_KEY_PREFIX = "mini-mq:message:";

    /**
     * 拼出单条消息详情的 Redis key。
     */
    public static String buildMessageKey(String messageId) {
        return MESSAGE_KEY_PREFIX + messageId;
    }
}
