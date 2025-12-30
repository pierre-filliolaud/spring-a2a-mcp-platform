package net.filecode.reviewer;

import net.filecode.a2a.Envelope;
import net.filecode.a2a.Subjects;
import net.filecode.common.NatsA2A;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;

import java.util.Map;
import java.util.UUID;

@SpringBootApplication
public class ReviewerAgentApplication {

    public static void main(String[] args) {
        SpringApplication.run(ReviewerAgentApplication.class, args);
    }

    @Bean
    NatsA2A nats(@Value("${app.natsUrl}") String url) throws Exception {
        return new NatsA2A(url);
    }

    @Bean
    CommandLineRunner runner(NatsA2A nats) {
        return args -> nats.subscribe(Subjects.REVIEWER, data -> {
            try {
                var om = nats.om();
                Envelope req = om.readValue(data, Envelope.class);

                String content = String.valueOf(req.payload().getOrDefault("content", ""));
                boolean ok = content.contains("# Backlog") && content.contains("## Epics");

                Envelope resp = new Envelope(
                        req.runId(),
                        UUID.randomUUID().toString(),
                        "reviewer-agent",
                        req.from(),
                        "REVIEW",
                        ok ? Map.of("status","OK") : Map.of("status","FAIL","issues", new String[]{"Missing header structure"})
                );

                return om.writeValueAsBytes(resp);
            } catch (Exception e) {
                return new byte[0];
            }
        });
    }
}