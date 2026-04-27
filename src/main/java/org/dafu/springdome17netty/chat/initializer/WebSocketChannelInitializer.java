package org.dafu.springdome17netty.chat.initializer;

import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.HttpServerCodec;
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolHandler;
import io.netty.handler.timeout.IdleStateHandler;
import org.dafu.springdome17netty.chat.handler.AuthHandshakeHandler;
import org.dafu.springdome17netty.chat.handler.ChatMessageHandler;
import org.dafu.springdome17netty.chat.util.JwtUtils;
import org.dafu.springdome17netty.chat.repository.UserChannelRepository;
import org.dafu.springdome17netty.chat.routing.MessageDispatcher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * @author:DaFu
 * @date: 2026/4/27 15:04
 * 每个新连接初始化 Pipeline（HTTP → 认证 → WebSocket → 业务）
 */
@Component
public class WebSocketChannelInitializer extends ChannelInitializer<SocketChannel> {

    @Autowired
    private JwtUtils jwtUtils;
    @Autowired
    private UserChannelRepository repository;
    @Autowired
    private MessageDispatcher dispatcher;

    @Override
    protected void initChannel(SocketChannel ch) {
        ChannelPipeline pipeline = ch.pipeline();
        // 1. HTTP 编解码器
        pipeline.addLast(new HttpServerCodec());
        // 2. HTTP 消息聚合（最大内容长度 64KB）
        pipeline.addLast(new HttpObjectAggregator(65536));
        // 3. Token 鉴权处理器
        pipeline.addLast(new AuthHandshakeHandler(jwtUtils));
        // 4. WebSocket 协议升级（自动处理 Close/Ping/Pong）
        pipeline.addLast(new WebSocketServerProtocolHandler("/ws", null, true, 65536));
        // 5. 心跳检测（读空闲 300 秒）
        pipeline.addLast(new IdleStateHandler(300, 0, 0, TimeUnit.SECONDS));
        // 6. 业务消息处理器
        pipeline.addLast(new ChatMessageHandler(repository, dispatcher));
    }
}
