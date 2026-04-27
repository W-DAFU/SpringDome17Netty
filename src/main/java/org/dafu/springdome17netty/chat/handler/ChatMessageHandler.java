package org.dafu.springdome17netty.chat.handler;

import io.netty.channel.*;
import io.netty.handler.codec.http.websocketx.*;
import io.netty.handler.timeout.IdleState;
import io.netty.handler.timeout.IdleStateEvent;
import lombok.extern.slf4j.Slf4j;
import org.dafu.springdome17netty.chat.constant.AttributeKeys;
import org.dafu.springdome17netty.chat.model.UserInfo;
import org.dafu.springdome17netty.chat.repository.UserChannelRepository;
import org.dafu.springdome17netty.chat.routing.MessageDispatcher;
/**
 * @author:DaFu
 * @date: 2026/4/27 15:02
 * WebSocket 帧处理器：处理文本消息、握手完成、心跳超时、断线清理
 */
@Slf4j
@ChannelHandler.Sharable
public class ChatMessageHandler extends SimpleChannelInboundHandler<TextWebSocketFrame> {

    private final UserChannelRepository repository;
    private final MessageDispatcher dispatcher;

    public ChatMessageHandler(UserChannelRepository repository, MessageDispatcher dispatcher) {
        super(false);
        this.repository = repository;
        this.dispatcher = dispatcher;
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, TextWebSocketFrame frame) {
        String json = frame.text();
        UserInfo sender = ctx.channel().attr(AttributeKeys.USER_INFO).get();
        if (sender == null) {
            log.warn("未认证连接发送消息，关闭");
            ctx.close();
            return;
        }
        dispatcher.dispatch(sender, json);
    }

    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object evt) {
        if (evt instanceof IdleStateEvent) {
            IdleStateEvent e = (IdleStateEvent) evt;
            if (e.state() == IdleState.READER_IDLE) {
                log.info("读空闲超时，关闭连接");
                ctx.close();
            }
        } else if (evt instanceof WebSocketServerProtocolHandler.HandshakeComplete) {
            // 握手成功，正式注册用户
            UserInfo userInfo = ctx.channel().attr(AttributeKeys.USER_INFO).get();
            if (userInfo != null) {
                repository.add(userInfo.getUserId(), userInfo.getUserType(), ctx.channel());
                log.info("用户上线完成: {} ({})，当前在线: {}", userInfo.getUserId(), userInfo.getUserType(), repository.onlineCount());
            }
        }
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) {
        // 连接断开，清理仓库
        UserInfo userInfo = ctx.channel().attr(AttributeKeys.USER_INFO).get();
        if (userInfo != null) {
            repository.remove(userInfo.getUserId(), userInfo.getUserType());
        }
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        log.error("连接异常", cause);
        ctx.close();
    }
}
