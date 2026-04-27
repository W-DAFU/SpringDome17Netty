package org.dafu.springdome17netty.chat.handler;

import io.netty.channel.*;
import io.netty.handler.codec.http.*;
import io.netty.util.CharsetUtil;
import lombok.extern.slf4j.Slf4j;
import org.dafu.springdome17netty.chat.constant.AttributeKeys;
import org.dafu.springdome17netty.chat.model.UserInfo;
import org.dafu.springdome17netty.chat.util.JwtUtils;

/**
 * HTTP 握手阶段处理器：校验 URL 中的 token 参数，提取用户信息绑定到 Channel
 *
 * @author:DaFu
 * @date: 2026/4/27 15:01
 */
@Slf4j
@ChannelHandler.Sharable
public class AuthHandshakeHandler extends SimpleChannelInboundHandler<FullHttpRequest> {

    private final JwtUtils jwtUtils;

    public AuthHandshakeHandler(JwtUtils jwtUtils) {
        super(false); // 不自动释放消息，由下游处理
        this.jwtUtils = jwtUtils;
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, FullHttpRequest request) {
        // 解析 token 参数
        String uri = request.uri();
        QueryStringDecoder decoder = new QueryStringDecoder(uri);
        String token = decoder.parameters().get("token") != null
                ? decoder.parameters().get("token").get(0) : null;

        if (token == null || token.isEmpty()) {
            sendErrorAndClose(ctx, HttpResponseStatus.UNAUTHORIZED, "缺少 token 参数");
            return;
        }

        try {
            // 校验 token 并提取用户信息
            UserInfo userInfo = jwtUtils.verify(token);
            // 绑定到 Channel 属性
            ctx.channel().attr(AttributeKeys.USER_INFO).set(userInfo);
            // 重写 URI，去掉 token 参数，以便后续 WebSocket 握手处理
            request.setUri("/ws");
            // 传递到下一个 Handler
            ctx.fireChannelRead(request.retain());
        } catch (Exception e) {
            log.warn("Token 校验失败: {}", e.getMessage());
            sendErrorAndClose(ctx, HttpResponseStatus.UNAUTHORIZED, "Token 无效或已过期");
        }
    }

    /**
     * 返回错误响应并关闭连接
     */
    private void sendErrorAndClose(ChannelHandlerContext ctx, HttpResponseStatus status, String msg) {
        FullHttpResponse response = new DefaultFullHttpResponse(
                HttpVersion.HTTP_1_1, status,
                io.netty.buffer.Unpooled.copiedBuffer(msg, CharsetUtil.UTF_8));
        response.headers().set(HttpHeaderNames.CONTENT_TYPE, "text/plain; charset=UTF-8");
        ctx.writeAndFlush(response).addListener(ChannelFutureListener.CLOSE);
    }
}