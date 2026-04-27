package org.dafu.springdome17netty.chat.lifecycle;

import io.netty.bootstrap.ServerBootstrap;
import io.netty.buffer.PooledByteBufAllocator;
import io.netty.channel.*;
import io.netty.channel.epoll.Epoll;
import io.netty.channel.epoll.EpollEventLoopGroup;
import io.netty.channel.epoll.EpollServerSocketChannel;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import lombok.extern.slf4j.Slf4j;
import org.dafu.springdome17netty.chat.initializer.WebSocketChannelInitializer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

import java.net.InetSocketAddress;

/**
 * @author:DaFu
 * @date: 2026/4/27 15:04
 * Netty WebSocket 服务器生命周期管理：
 * 实现 SmartLifecycle，在 Spring 容器刷新完成后启动，在关闭时优雅退出
 */
@Slf4j
@Component
public class ChatWebSocketServer implements SmartLifecycle {

    @Value("${netty.websocket.port:9090}")
    private int port;

    @Autowired
    private WebSocketChannelInitializer channelInitializer;

    private EventLoopGroup bossGroup;
    private EventLoopGroup workerGroup;
    private Channel serverChannel;
    private volatile boolean running = false;

    @Override
    public void start() {
        new Thread(() -> {
            // 根据操作系统选择 Epoll 或 NIO
            if (Epoll.isAvailable()) {
                bossGroup = new EpollEventLoopGroup(1);
                workerGroup = new EpollEventLoopGroup();
                log.info("使用 Epoll 传输");
            } else {
                bossGroup = new NioEventLoopGroup(1);
                workerGroup = new NioEventLoopGroup();
                log.info("使用 NIO 传输");
            }

            try {
                ServerBootstrap b = new ServerBootstrap();
                b.group(bossGroup, workerGroup)
                        .channel(Epoll.isAvailable() ? EpollServerSocketChannel.class : NioServerSocketChannel.class)
                        .localAddress(new InetSocketAddress(port))
                        .option(ChannelOption.SO_BACKLOG, 1024)      // 连接队列大小
                        .childOption(ChannelOption.SO_KEEPALIVE, true)
                        .childOption(ChannelOption.TCP_NODELAY, true)
                        .childOption(ChannelOption.ALLOCATOR, PooledByteBufAllocator.DEFAULT) // 内存池
                        .childHandler(channelInitializer);

                serverChannel = b.bind().sync().channel();
                running = true;
                log.info("Netty WebSocket 服务器启动完成，监听端口: {}", port);
                // 阻塞直到服务器关闭
                serverChannel.closeFuture().sync();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.error("Netty 服务器启动被中断", e);
            } finally {
                stop();
            }
        }, "netty-chat-server").start();
    }

    @Override
    public void stop() {
        running = false;
        if (serverChannel != null) {
            serverChannel.close();
        }
        if (bossGroup != null) {
            bossGroup.shutdownGracefully();
        }
        if (workerGroup != null) {
            workerGroup.shutdownGracefully();
        }
        log.info("Netty WebSocket 服务器已关闭");
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    // 在所有 Bean 初始化完成后最后启动（相位值最大）
    @Override
    public int getPhase() {
        return Integer.MAX_VALUE;
    }
}