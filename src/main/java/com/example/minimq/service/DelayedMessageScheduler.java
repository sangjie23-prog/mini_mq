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
     * 定时扫描到期延迟消息，并转移到待消费队列。
     */
    @Scheduled(fixedDelay = 1000)
    public void scanDueMessages() {
        long now = Instant.now().toEpochMilli();
        Set<String> dueMessageIds = messageService.findDueDelayMessageIds(now, MOVE_BATCH_SIZE);

        if (dueMessageIds == null || dueMessageIds.isEmpty()) {
            return;
        }

        for (String messageId : dueMessageIds) {
            messageService.moveDelayMessageToReady(messageId);
        }
    }
}
