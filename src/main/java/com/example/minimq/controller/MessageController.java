package com.example.minimq.controller;

import com.example.minimq.dto.MessageResponse;
import com.example.minimq.dto.SendDelayMessageRequest;
import com.example.minimq.dto.SendMessageRequest;
import com.example.minimq.service.MessageService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/messages")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    /**
     * 发送普通消息。
     * 当前阶段只负责入队，不处理消费逻辑。
     */
    @PostMapping("/send")
    public MessageResponse sendMessage(@Valid @RequestBody SendMessageRequest request) {
        return messageService.sendMessage(request);
    }

    /**
     * 发送延迟消息。
     * 当前只写入延迟队列，后续阶段再实现定时扫描和转移。
     */
    @PostMapping("/send-delay")
    public MessageResponse sendDelayMessage(@Valid @RequestBody SendDelayMessageRequest request) {
        return messageService.sendDelayMessage(request);
    }

    /**
     * 查询单条消息详情。
     */
    @GetMapping("/{messageId}")
    public MessageResponse getMessage(@PathVariable String messageId) {
        return messageService.getMessage(messageId);
    }

    /**
     * 查询死信队列中的消息列表。
     */
    @GetMapping("/dead")
    public List<MessageResponse> getDeadMessages() {
        return messageService.getDeadMessages();
    }
}
