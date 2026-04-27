package org.dafu.springdome17netty.chat.model;

/**
 * @author:DaFu
 * @date: 2026/4/27 14:56
 * 用户身份类型
 */
public enum  UserType {
    /** 普通用户 */
    USER,
    /** 企业 */
    ENTERPRISE,
    /** 平台管理员（最高权限，可发广播） */
    PLATFORM
}
