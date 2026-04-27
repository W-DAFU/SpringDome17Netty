package org.dafu.springdome17netty.chat.model;

import lombok.AllArgsConstructor;
import lombok.Data;
/**
 * @author:DaFu
 * @date: 2026/4/27 14:57
 * 绑定在 Netty Channel 上的用户连接信息
 */
@Data
@AllArgsConstructor
public class UserInfo {
    /** 用户或企业 ID */
    private String userId;
    /** 用户类型 */
    private UserType userType;
    /** 登录时间戳 */
    private long loginTime;
}