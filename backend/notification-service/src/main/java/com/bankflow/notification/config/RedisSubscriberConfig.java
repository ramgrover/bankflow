package com.bankflow.notification.config;

import com.bankflow.notification.messaging.TransferEventListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

@Configuration
public class RedisSubscriberConfig {

    /** Channel published by the transfer service. */
    public static final String TRANSFER_EVENTS_CHANNEL = "bankflow.transfer-events";

    @Bean
    public RedisMessageListenerContainer redisListenerContainer(
            RedisConnectionFactory connectionFactory,
            TransferEventListener transferEventListener) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        container.addMessageListener(transferEventListener, new ChannelTopic(TRANSFER_EVENTS_CHANNEL));
        return container;
    }
}
