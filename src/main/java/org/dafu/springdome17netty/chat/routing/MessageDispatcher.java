package org.dafu.springdome17netty.chat.routing;

import com.alibaba.fastjson.JSON;
import io.netty.channel.Channel;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import lombok.extern.slf4j.Slf4j;
import org.dafu.springdome17netty.chat.model.ChatMessage;
import org.dafu.springdome17netty.chat.model.UserInfo;
import org.dafu.springdome17netty.chat.model.UserType;
import org.dafu.springdome17netty.chat.repository.UserChannelRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 消息分发器：根据消息类型将消息推送到目标连接
 * <p>
 * 支持的消息类型：
 * <ul>
 *   <li>SINGLE：点对点聊天（支持 用户↔用户、企业↔企业、用户↔企业）</li>
 *   <li>BROADCAST_ENTERPRISE：通知所有企业（仅平台管理员可发）</li>
 *   <li>BROADCAST_USER：通知所有普通用户（仅平台管理员可发）</li>
 *   <li>BROADCAST_ALL：通知所有人（仅平台管理员可发）</li>
 * </ul>
 */
@Slf4j
@Component
public class MessageDispatcher {

    @Autowired
    private UserChannelRepository repository;

    /**
     * 消息路由入口
     *
     * @param sender      发送者信息
     * @param messageJson 客户端原始 JSON 字符串
     */
    public void dispatch(UserInfo sender, String messageJson) {
        ChatMessage msg;
        try {
            msg = JSON.parseObject(messageJson, ChatMessage.class);
        } catch (Exception e) {
            log.error("消息JSON解析失败: {}", messageJson, e);
            return;
        }
        if (msg.getType() == null) {
            log.warn("消息缺少 type 字段");
            return;
        }
        // 补充默认 contentType (向后兼容)，若无则默认为 TEXT
        if (msg.getContentType() == null || msg.getContentType().isEmpty()) {
            msg.setContentType("TEXT");
        }

        switch (msg.getType().toUpperCase()) {
            case "SINGLE":
                // 点对点聊天，任意身份均可使用
                sendSingle(sender, msg);
                break;
            case "BROADCAST_ENTERPRISE":
                // 通知所有企业，仅平台管理员用户有权限
                if (sender.getUserType() != UserType.PLATFORM) {
                    log.warn("非企业用户 {} 企图发送企业广播", sender.getUserId());
                    return;
                }
                broadcastEnterprises(msg);
                break;
            case "BROADCAST_USER":
                // 通知所有普通用户，仅平台管理员用户有权限
                if (sender.getUserType() != UserType.PLATFORM) {
                    log.warn("非企业用户 {} 企图发送通知所有用户的广播", sender.getUserId());
                    return;
                }
                broadcastUsers(msg);
                break;
            case "BROADCAST_ALL":
                // 通知所有人（用户+企业），仅平台管理员用户有权限
                if (sender.getUserType() != UserType.PLATFORM) {
                    log.warn("非企业用户 {} 企图发送全员广播", sender.getUserId());
                    return;
                }
                broadcastAll(msg);
                break;
            default:
                log.warn("未知消息类型: {}", msg.getType());
        }
    }

    /**
     * 点对点发送：根据目标 ID 前缀判断接收者类型
     * - 以 "ent_" 开头 → 企业
     * - 其他 → 普通用户
     */
    private void sendSingle(UserInfo sender, ChatMessage msg) {
        String targetId = msg.getTo();
        if (targetId == null || targetId.isEmpty()) {
            log.warn("点对点消息缺少 to 字段");
            return;
        }
        Channel targetChannel;
        if (targetId.startsWith("ent_")) {
            targetChannel = repository.findByEnterpriseId(targetId);
        } else {
            targetChannel = repository.findByUserId(targetId);
        }

        if (targetChannel != null && targetChannel.isActive()) {
            targetChannel.writeAndFlush(new TextWebSocketFrame(JSON.toJSONString(msg)));
        } else {
            // 离线消息可在此处持久化
            log.info("目标 {} 不在线，消息可暂存", targetId);
        }
    }

    /**
     * 群发消息给所有企业
     */
    private void broadcastEnterprises(ChatMessage msg) {
        String json = JSON.toJSONString(msg);
        for (Channel ch : repository.getAllEnterpriseChannels()) {
            if (ch.isActive()) {
                ch.writeAndFlush(new TextWebSocketFrame(json));
            }
        }
    }

    /**
     * 群发消息给所有普通用户
     */
    private void broadcastUsers(ChatMessage msg) {
        String json = JSON.toJSONString(msg);
        for (Channel ch : repository.getAllUserChannels()) {
            if (ch.isActive()) {
                ch.writeAndFlush(new TextWebSocketFrame(json));
            }
        }
    }

    /**
     * 群发消息给所有在线连接（用户 + 企业）
     */
    private void broadcastAll(ChatMessage msg) {
        String json = JSON.toJSONString(msg);
        repository.getAllChannels().writeAndFlush(new TextWebSocketFrame(json));
    }
}