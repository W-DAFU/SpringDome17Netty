package org.dafu.springdome17netty.controller;

import org.dafu.springdome17netty.chat.repository.UserChannelRepository;
import org.dafu.springdome17netty.chat.util.JwtUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * @author:DaFu
 * @date: 2026/4/27 15:05
 * 简单的监控端点
 */
@RestController
@RequestMapping("/monitor")
public class MonitorController {

    @Autowired
    private UserChannelRepository repository;

    @Autowired
    private JwtUtils jwtUtils;

    /**
     * 在线人数统计（按用户类型）
     * @return Map 包含 USER, ENTERPRISE, PLATFORM, TOTAL 的数量
     */
    @GetMapping("/online")
    public Map<String, Long> onlineCount() {
        return repository.getOnlineCountByType();
    }


    @GetMapping("/token")
    public String getToken(@RequestParam String userId,
                           @RequestParam(defaultValue = "USER") String type,
                           @RequestParam(defaultValue = "86400000") long expireMs) {
        return jwtUtils.generate(userId, type, expireMs);
    }
}