package com.example.minimq.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class MessageTest {

    @Test
    void testCreateNormalMessage() {
        Message message = Message.of("test content", null);

        assertNotNull(message.getMessageId());
        assertEquals("test content", message.getContent());
        assertEquals(MessageStatus.PENDING, message.getStatus());
        assertEquals(0, message.getRetryCount());
        assertEquals(3, message.getMaxRetryCount());
        assertNotNull(message.getCreateTime());
        assertFalse(message.isDelayedMessage());
    }

    @Test
    void testCreateDelayedMessage() {
        Message message = Message.of("delay content", 60000L);

        assertNotNull(message.getMessageId());
        assertEquals("delay content", message.getContent());
        assertEquals(MessageStatus.DELAYED, message.getStatus());
        assertEquals(60000L, message.getDelayTime());
        assertTrue(message.isDelayedMessage());
    }

    @Test
    void testIncrementRetryCount() {
        Message message = Message.of("test content", null);

        assertEquals(0, message.getRetryCount());
        assertTrue(message.canRetry());

        message.incrementRetryCount();
        assertEquals(1, message.getRetryCount());
        assertNotNull(message.getUpdateTime());
    }

    @Test
    void testCanRetry() {
        Message message = Message.of("test content", null);
        message.setMaxRetryCount(3);

        message.setRetryCount(0);
        assertTrue(message.canRetry());

        message.setRetryCount(2);
        assertTrue(message.canRetry());

        message.setRetryCount(3);
        assertFalse(message.canRetry());
    }

    @Test
    void testMessageConstructor() {
        LocalDateTime now = LocalDateTime.now();
        Message message = new Message("custom-id", "builder content", MessageStatus.READY, 5, 10, now, now, 30000L);

        assertEquals("custom-id", message.getMessageId());
        assertEquals("builder content", message.getContent());
        assertEquals(MessageStatus.READY, message.getStatus());
        assertEquals(5, message.getRetryCount());
        assertEquals(10, message.getMaxRetryCount());
        assertEquals(30000L, message.getDelayTime());
    }
}
