package com.example.minimq.model;

/**
 * 消息状态只覆盖 MVP 当前需要的生命周期。
 * 后续如果要扩展 ACK、事务消息等能力，再补充新的状态。
 */
public enum MessageStatus {
    PENDING,
    DELAYED,
    READY,
    CONSUMING,
    SUCCESS,
    RETRY,
    DEAD
}
