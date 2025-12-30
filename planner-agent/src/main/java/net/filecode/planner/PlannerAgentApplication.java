package net.filecode.planner;

import net.filecode.a2a.Envelope;
import net.filecode.a2a.Subjects;
import net.filecode.common.NatsA2A;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@SpringBootApplication
public class PlannerAgentApplication {

    public static void main(String[] args) {
        SpringApplication.run(PlannerAgentApplication.class, args);
    }

    @Bean
    NatsA2A nats(@Value("${app.natsUrl}") String url) throws Exception {
        return new NatsA2A(url);
    }

    @Bean
    CommandLineRunner runner(NatsA2A nats) {
        return args -> nats.subscribe(Subjects.PLANNER, data -> {
            try {
                var om = nats.om();
                Envelope req = om.readValue(data, Envelope.class);

                // MVP plan: always backlog then reviewer
                Map<String, Object> payload = Map.of(
                        "steps", List.of(
                                Map.of("agent", "backlog-agent", "task", "Update backlog.md according to the request"),
                                Map.of("agent", "reviewer-agent", "task", "Review backlog.md changes for consistency")
                        )
                );

                Envelope resp = new Envelope(
                        req.runId(),
                        UUID.randomUUID().toString(),
                        "planner-agent",
                        req.from(),
                        "PLAN",
                        payload
                );
                return om.writeValueAsBytes(resp);
            } catch (Exception e) {
                return new byte[0];
            }
        });
    }
}