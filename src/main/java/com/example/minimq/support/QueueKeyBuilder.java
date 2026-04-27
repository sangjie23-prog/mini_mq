package com.example.minimq.support;

import com.example.minimq.constant.RedisKeyConstants;

/**
 * 统一构造 Topic 维度的队列 key。
 * 这样后续引入消费者组时，只需要继续扩展这里即可。
 */
public final class QueueKeyBuilder {

    private QueueKeyBuilder() {
    }

    public static String buildReadyQueueKey(String topic) {
        return String.format(RedisKeyConstants.READY_QUEUE_PREFIX, topic);
    }

    public static String buildDelayQueueKey(String topic) {
        return String.format(RedisKeyConstants.DELAY_QUEUE_PREFIX, topic);
    }

    public static String buildDeadQueueKey(String topic) {
        return String.format(RedisKeyConstants.DEAD_QUEUE_PREFIX, topic);
    }
}
