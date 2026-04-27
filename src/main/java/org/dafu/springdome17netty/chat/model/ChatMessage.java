package org.dafu.springdome17netty.chat.model;

import lombok.Data;

/**
 * @author:DaFu
 * @date: 2026/4/27 14:57
 * 客户端与服务端交互的 JSON 消息体（扩展支持多媒体类型）
 */
@Data
public class ChatMessage {
    /**
     * 消息类型：SINGLE / BROADCAST_ENTERPRISE / BROADCAST_ALL
     */
    private String type;
    /**
     * 发送者 ID
     */
    private String from;
    /**
     * 接收者 ID（点对点使用）
     */
    private String to;
    /**
     * 消息内容类型：TEXT, IMAGE, VIDEO, CARD 等
     */
    private String contentType;
    /**
     * 消息内容（文本或资源 URL）
     */
    private String content;
    /**
     * 时间戳（毫秒）
     */
    private long timestamp;
}