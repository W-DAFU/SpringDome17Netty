package org.dafu.springdome17netty.chat.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 广播权限配置
 */
@Data
@Component
@ConfigurationProperties(prefix = "broadcast")
public class BroadcastProperties {
    /** 允许发送广播的用户类型列表，支持 ALL 特殊值 */
    private List<String> allowedRoles = List.of("PLATFORM");
}