package org.dafu.springdome17netty.chat.util;
import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import org.dafu.springdome17netty.chat.model.UserInfo;
import org.dafu.springdome17netty.chat.model.UserType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Date;
/**
 * JWT 令牌工具类
 * @author:DaFu
 * @date: 2026/4/27 14:59
 */
@Component
public class JwtUtils {

    @Value("${jwt.secret}")
    private String secret;

    /**
     * 生成 JWT Token
     *
     * @param userId   用户 ID
     * @param userType 用户类型
     * @param expireMs 过期时长（毫秒）
     * @return JWT 字符串
     */
    public String generate(String userId, String userType, long expireMs) {
        Algorithm algorithm = Algorithm.HMAC256(secret);
        return JWT.create()
                .withSubject(userId)
                .withClaim("type", userType)
                .withExpiresAt(new Date(System.currentTimeMillis() + expireMs))
                .sign(algorithm);
    }

    /**
     * 校验 Token 并提取用户信息
     *
     * @param token JWT 字符串
     * @return UserInfo 对象
     * @throws JWTVerificationException 校验失败时抛出
     */
    public UserInfo verify(String token) throws JWTVerificationException {
        Algorithm algorithm = Algorithm.HMAC256(secret);
        JWTVerifier verifier = JWT.require(algorithm).build();
        DecodedJWT jwt = verifier.verify(token);
        String userId = jwt.getSubject();
        String typeStr = jwt.getClaim("type").asString();
        UserType userType = UserType.valueOf(typeStr);
        return new UserInfo(userId, userType, System.currentTimeMillis());
    }
}