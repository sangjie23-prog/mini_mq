package com.example.minimq.service;

import java.time.Instant;
import java.util.Set;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class DelayedMessageScheduler {

    private static final long MOVE_BATCH_SIZE = 100L;

    private final MessageService messageService;

    public DelayedMessageScheduler(MessageService messageService) {
        this.messageService = messageService;
    }

    /**
     * 定时扫描所有 Topic 下到期的延迟消息，并转移到各自的待消费队列。
     */
    @Scheduled(fixedDelay = 1000)
    public void scanDueMessages() {
        long now = Instant.now().toEpochMilli();

        for (String topic : messageService.getTopics()) {
            Set<String> dueMessageIds = messageService.findDueDelayMessageIds(topic, now, MOVE_BATCH_SIZE);
            if (dueMessageIds == null || dueMessageIds.isEmpty()) {
                continue;
            }

            for (String messageId : dueMessageIds) {
                messageService.moveDelayMessageToReady(topic, messageId);
            }
        }
    }
}
