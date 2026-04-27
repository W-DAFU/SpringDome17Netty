package org.dafu.springdome17netty.chat.repository;

import io.netty.channel.Channel;
import io.netty.channel.group.ChannelGroup;
import io.netty.channel.group.DefaultChannelGroup;
import io.netty.util.concurrent.GlobalEventExecutor;
import lombok.extern.slf4j.Slf4j;
import org.dafu.springdome17netty.chat.constant.AttributeKeys;
import org.dafu.springdome17netty.chat.model.UserInfo;
import org.dafu.springdome17netty.chat.model.UserType;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 在线用户连接仓库，区分普通用户与企业，并提供全量广播通道
 * 采用 ConcurrentHashMap + ChannelGroup 保证高并发安全
 */
@Slf4j
@Component
public class UserChannelRepository {

    /**
     * 普通用户 ID -> Channel
     */
    private final ConcurrentHashMap<String, Channel> userChannelMap = new ConcurrentHashMap<>();
    /**
     * 企业 ID -> Channel
     */
    private final ConcurrentHashMap<String, Channel> enterpriseChannelMap = new ConcurrentHashMap<>();
    /**
     * 全量 Channel 组（用于全员广播）
     */
    private final ChannelGroup allChannels = new DefaultChannelGroup(GlobalEventExecutor.INSTANCE);

    /**
     * 注册上线通道
     *
     * @param userId  用户/企业 ID
     * @param type    用户类型
     * @param channel Netty Channel
     */
    public void add(String userId, UserType type, Channel channel) {
        Map<String, Channel> map = (type == UserType.ENTERPRISE) ? enterpriseChannelMap : userChannelMap;
        // 若已存在同 ID 连接，关闭旧连接（单点登录风格）
        Channel old = map.put(userId, channel);
        if (old != null && old.isActive()) {
            old.close();
            log.info("踢掉旧连接: {}", userId);
        }
        allChannels.add(channel);
        log.info("用户上线: {} ({})", userId, type);
    }

    /**
     * 移除下线通道
     */
    public void remove(String userId, UserType type) {
        Map<String, Channel> map = (type == UserType.ENTERPRISE) ? enterpriseChannelMap : userChannelMap;
        Channel channel = map.remove(userId);
        if (channel != null) {
            allChannels.remove(channel);
        }
        log.info("用户离线: {} ({})", userId, type);
    }

    /**
     * 查找普通用户 Channel
     */
    public Channel findByUserId(String userId) {
        return userChannelMap.get(userId);
    }

    /**
     * 查找企业 Channel
     */
    public Channel findByEnterpriseId(String enterpriseId) {
        return enterpriseChannelMap.get(enterpriseId);
    }

    /**
     * 获取所有企业 Channel（用于企业广播）
     */
    public Collection<Channel> getAllEnterpriseChannels() {
        return enterpriseChannelMap.values();
    }

    /**
     * 获取所有普通用户的 Channel 集合（用于普通用户广播）
     */
    public Collection<Channel> getAllUserChannels() {
        return userChannelMap.values();
    }

    /**
     * 获取全部 ChannelGroup（用于全员广播）
     */
    public ChannelGroup getAllChannels() {
        return allChannels;
    }

    /**
     * 当前在线总数
     */
    public long onlineCount() {
        return allChannels.size();
    }
    /**
     * 按用户类型统计在线人数，并返回总计
     * @return Map 包含 USER, ENTERPRISE, PLATFORM, TOTAL 的数量
     */
    public Map<String, Long> getOnlineCountByType() {
        Map<String, Long> countMap = new HashMap<>();
        long userCount = 0;
        long enterpriseCount = 0;
        long platformCount = 0;

        // 遍历所有在线 Channel，从绑定的 UserInfo 中获取用户类型
        for (Channel ch : allChannels) {
            UserInfo info = ch.attr(AttributeKeys.USER_INFO).get();
            if (info != null) {
                switch (info.getUserType()) {
                    case USER:
                        userCount++;
                        break;
                    case ENTERPRISE:
                        enterpriseCount++;
                        break;
                    case PLATFORM:
                        platformCount++;
                        break;
                }
            }
        }

        countMap.put("USER", userCount);
        countMap.put("ENTERPRISE", enterpriseCount);
        countMap.put("PLATFORM", platformCount);
        countMap.put("TOTAL", userCount + enterpriseCount + platformCount);
        return countMap;
    }
}
