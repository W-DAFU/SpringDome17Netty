package org.dafu.springdome17netty.chat.constant;

import io.netty.util.AttributeKey;
import org.dafu.springdome17netty.chat.model.UserInfo;

/**
 * Netty Channel 属性 Key 定义
 * @author:DaFu
 * @date: 2026/4/27 14:58
 */
public class AttributeKeys {
    /** 存放用户信息 */
    public static final AttributeKey<UserInfo> USER_INFO = AttributeKey.valueOf("userInfo");
}
