package com.example.minimq.service;

import com.example.minimq.model.MessageEntity;
import jakarta.annotation.PostConstruct;
import java.util.concurrent.ThreadPoolExecutor;
import org.springframework.stereotype.Component;

@Component
public class MessageConsumer {

    private final MessageService messageService;
    private final ThreadPoolExecutor messageConsumerExecutor;

    public MessageConsumer(MessageService messageService, ThreadPoolExecutor messageConsumerExecutor) {
        this.messageService = messageService;
        this.messageConsumerExecutor = messageConsumerExecutor;
    }

    /**
     * 应用启动后开启后台轮询线程。
     * 当前按 Topic 逐个轮询 ready 队列，后续再演进到消费者组模型。
     */
    @PostConstruct
    public void start() {
        Thread pollerThread = new Thread(this::pollLoop, "mini-mq-poller");
        pollerThread.setDaemon(true);
        pollerThread.start();
    }

    private void pollLoop() {
        while (true) {
            boolean hasMessage = false;

            try {
                for (String topic : messageService.getTopics()) {
                    String messageId = messageService.pollReadyMessageId(topic);
                    if (messageId == null) {
                        continue;
                    }

                    hasMessage = true;
                    messageConsumerExecutor.execute(() -> consumeMessage(messageId));
                }

                if (!hasMessage) {
                    Thread.sleep(500L);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception e) {
                try {
                    Thread.sleep(1000L);
                } catch (InterruptedException interruptedException) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
    }

    /**
     * 当前消费链路：
     * 1. 标记为 CONSUMING
     * 2. 命中 FAIL 规则时进入重试/死信逻辑
     * 3. 否则标记为 SUCCESS
     */
    private void consumeMessage(String messageId) {
        MessageEntity messageEntity = messageService.markMessageConsuming(messageId);

        if (messageService.shouldSimulateFailure(messageEntity)) {
            String errorMessage = "simulated consume failure, payload contains FAIL";
            messageService.markMessageRetry(messageId, errorMessage);
            return;
        }

        messageService.markMessageSuccess(messageId);
    }
}
