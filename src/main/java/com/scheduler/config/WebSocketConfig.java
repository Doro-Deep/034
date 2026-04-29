package com.scheduler.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * WebSocket 配置类
 * 用于实现任务执行状态的实时监控
 * 
 * @author scheduler
 * @version 1.0.0
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    /**
     * 配置消息代理
     */
    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        // 配置消息代理前缀
        // 客户端订阅地址的前缀信息，也就是客户端接收服务端消息的地址的前缀信息
        config.enableSimpleBroker("/topic", "/queue");
        
        // 配置应用目的地前缀
        // 服务端接收客户端消息的地址的前缀信息
        config.setApplicationDestinationPrefixes("/app");
        
        // 配置用户目的地前缀
        // 点对点使用的订阅前缀（客户端订阅路径上会体现出来）
        config.setUserDestinationPrefix("/user");
    }

    /**
     * 注册 STOMP 端点
     */
    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // 注册一个 /ws 端点，客户端可以通过这个端点连接 WebSocket
        // setAllowedOrigins("*") 允许跨域访问
        // withSockJS() 启用 SockJS 支持，以便在不支持 WebSocket 的浏览器中使用
        registry.addEndpoint("/ws")
                .setAllowedOrigins("*")
                .withSockJS();
    }
}
