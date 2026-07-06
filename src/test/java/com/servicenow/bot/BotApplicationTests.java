package com.servicenow.bot;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"discord.bot.enabled=false",
		"DISCORD_BOT_TOKEN=test-token",
		"IA_API_KEY=test-key"
})
class BotApplicationTests {

	@Test
	void contextLoads() {
	}

}
