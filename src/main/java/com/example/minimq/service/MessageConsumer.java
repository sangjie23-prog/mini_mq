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
     * 应用启动后开启一个后台轮询线程。
     * 轮询线程只负责取消息，真正消费交给线程池执行。
     */
    @PostConstruct
    public void start() {
        Thread pollerThread = new Thread(this::pollLoop, "mini-mq-poller");
        pollerThread.setDaemon(true);
        pollerThread.start();
    }

    private void pollLoop() {
        while (true) {
            try {
                String messageId = messageService.pollReadyMessageId();
                if (messageId == null) {
                    Thread.sleep(500L);
                    continue;
                }

                messageConsumerExecutor.execute(() -> consumeMessage(messageId));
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
     * 第七阶段加入失败重试逻辑：
     * 1. 先把消息标记为 CONSUMING
     * 2. 命中失败规则时进入 RETRY，并重新投递
     * 3. 否则标记为 SUCCESS
     */
    private void consumeMessage(String messageId) {
        MessageEntity messageEntity = messageService.markMessageConsuming(messageId);

        if (messageService.shouldSimulateFailure(messageEntity)) {
            String errorMessage = "simulated consume failure, payload contains FAIL";
            messageService.markMessageRetry(messageId, errorMessage);
            return;
        }

        // 当前未命中失败规则时，仍然按成功消费处理。
        messageService.markMessageSuccess(messageId);
    }
}
