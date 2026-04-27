package org.dafu.springdome17netty.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

/**
 * 全局跨域配置，允许 H5 页面请求
 */
@Configuration
public class GlobalCorsConfig {

    @Bean
    public CorsFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();
        // 1. 允许所有来源（开发环境用，生产需指定域名）
        config.addAllowedOriginPattern("*");
        // 2. 允许所有请求头
        config.addAllowedHeader("*");
        // 3. 允许所有方法（GET/POST/PUT...）
        config.addAllowedMethod("*");
        // 4. 允许携带 cookie / token
        config.setAllowCredentials(true);
        // 5. 预检请求缓存时间（秒）
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return new CorsFilter(source);
    }
}