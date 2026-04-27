package com.example.minimq.constant;

/**
 * Redis key 常量。
 * 多 Topic 阶段只保留前缀和全局集合常量，具体队列 key 交给 QueueKeyBuilder 生成。
 */
public final class RedisKeyConstants {

    private RedisKeyConstants() {
    }

    public static final String TOPIC_SET_KEY = "mini-mq:topics";

    public static final String MESSAGE_KEY_PREFIX = "mini-mq:message:";

    public static final String READY_QUEUE_PREFIX = "mini-mq:topic:%s:queue:ready";

    public static final String DELAY_QUEUE_PREFIX = "mini-mq:topic:%s:queue:delay";

    public static final String DEAD_QUEUE_PREFIX = "mini-mq:topic:%s:queue:dead";

    public static String buildMessageKey(String messageId) {
        return MESSAGE_KEY_PREFIX + messageId;
    }
}
