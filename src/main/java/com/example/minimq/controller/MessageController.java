package com.example.minimq.controller;

import com.example.minimq.model.Message;
import com.example.minimq.service.MessageService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/messages")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    @PostMapping("/send")
    public ResponseEntity<Map<String, Object>> sendNormalMessage(@RequestBody Map<String, String> request) {
        String content = request.get("content");
        if (content == null || content.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "content 不能为空"));
        }

        Message message = messageService.sendNormalMessage(content);
        return ResponseEntity.ok(Map.of(
                "messageId", message.getMessageId(),
                "status", message.getStatus().toString(),
                "content", message.getContent()
        ));
    }

    @PostMapping("/send-delay")
    public ResponseEntity<Map<String, Object>> sendDelayMessage(@RequestBody Map<String, Object> request) {
        String content = (String) request.get("content");
        Long delaySeconds = ((Number) request.get("delaySeconds")).longValue();

        if (content == null || content.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "content 不能为空"));
        }
        if (delaySeconds == null || delaySeconds <= 0) {
            return ResponseEntity.badRequest().body(Map.of("error", "delaySeconds 必须大于 0"));
        }

        Message message = messageService.sendDelayMessage(content, delaySeconds);
        return ResponseEntity.ok(Map.of(
                "messageId", message.getMessageId(),
                "status", message.getStatus().toString(),
                "content", message.getContent(),
                "delaySeconds", delaySeconds
        ));
    }

    @GetMapping("/{messageId}")
    public ResponseEntity<Message> getMessageById(@PathVariable String messageId) {
        Message message = messageService.getMessageById(messageId);
        if (message == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(message);
    }

    @GetMapping("/dead")
    public ResponseEntity<Map<String, Object>> getDeadMessages() {
        List<Message> deadMessages = messageService.getDeadMessages();
        return ResponseEntity.ok(Map.of(
                "count", deadMessages.size(),
                "messages", deadMessages
        ));
    }
}
