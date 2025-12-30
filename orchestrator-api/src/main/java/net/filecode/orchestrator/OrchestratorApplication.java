package net.filecode.orchestrator;

import net.filecode.common.NatsA2A;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestClient;

@SpringBootApplication
public class OrchestratorApplication {
    public static void main(String[] args) {
        SpringApplication.run(OrchestratorApplication.class, args);
    }

    @Bean
    NatsA2A nats(@Value("${app.natsUrl}") String url) throws Exception {
        return new NatsA2A(url);
    }

    @Bean
    RestClient restClient(@Value("${app.mcpFsUrl}") String baseUrl) {
        return RestClient.builder().baseUrl(baseUrl).build();
    }
}