package org.dafu.springdome17netty.chat.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * @author:DaFu
 * @date: 2026/4/27 15:06
 * Netty 配置属性（与 application.yml 映射）
 */
@Data
@Component
@ConfigurationProperties(prefix = "netty.websocket")
public class NettyProperties {
    private int port = 9090;
    private String path = "/ws";
    private int bossThreads = 1;
    private int workerThreads = 16;
    private int maxFrameSize = 65536;
}