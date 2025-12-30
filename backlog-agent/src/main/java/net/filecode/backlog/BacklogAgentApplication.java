package net.filecode.backlog;

import net.filecode.a2a.BacklogOps;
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
public class BacklogAgentApplication {

    public static void main(String[] args) {
        SpringApplication.run(BacklogAgentApplication.class, args);
    }

    @Bean
    NatsA2A nats(@Value("${app.natsUrl}") String url) throws Exception {
        return new NatsA2A(url);
    }

    private static String template() {
        return """
      # Backlog

      ## Epics
      """;
    }

    @Bean
    CommandLineRunner runner(NatsA2A nats) {
        return args -> nats.subscribe(Subjects.BACKLOG, data -> {
            try {
                var om = nats.om();
                Envelope req = om.readValue(data, Envelope.class);

                String question = String.valueOf(req.payload().getOrDefault("question", "")).trim();
                String featureTitle = question.isBlank() ? "New Feature" : question;

                String markdown = """
          
          ### EPIC-TBD — %s
          - **Status:** Proposed
          - **Priority:** P2
          - **Owner:** TBD
          - **Goal:** TBD

          #### User Stories
          - **US-TBD** — As a user, I can ... so that ...
            - **Acceptance Criteria**
              - TBD

          #### Technical Tasks
          - **TASK-TBD** — TBD
          """.formatted(featureTitle);

                BacklogOps ops = new BacklogOps(
                        "backlog.md",
                        true,
                        template(),
                        List.of(new BacklogOps.AppendMarkdown(markdown))
                );

                Envelope resp = new Envelope(
                        req.runId(),
                        UUID.randomUUID().toString(),
                        "backlog-agent",
                        req.from(),
                        "OPS",
                        Map.of("ops", ops)
                );

                return om.writeValueAsBytes(resp);
            } catch (Exception e) {
                return new byte[0];
            }
        });
    }
}