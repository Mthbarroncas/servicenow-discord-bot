package com.servicenow.bot.config;

import com.servicenow.bot.listener.BotListener;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BotConfig {

    @Value("${discord.bot.token}")
    private String botToken;

    @Bean
    @ConditionalOnProperty(name = "discord.bot.enabled", havingValue = "true", matchIfMissing = true)
    public JDA jda(BotListener botListener) throws InterruptedException {
        return JDABuilder.createDefault(botToken)
                .addEventListeners(botListener)
                .build()
                .awaitReady();
    }
}
