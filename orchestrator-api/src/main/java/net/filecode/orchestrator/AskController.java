package net.filecode.orchestrator;

import net.filecode.a2a.BacklogOps;
import net.filecode.a2a.Envelope;
import net.filecode.a2a.Subjects;
import net.filecode.common.NatsA2A;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import java.util.*;

@RestController
public class AskController {

    private final NatsA2A nats;
    private final RestClient mcp;
    private final com.fasterxml.jackson.databind.ObjectMapper om;

    public AskController(NatsA2A nats, RestClient mcp) {
        this.nats = nats;
        this.mcp = mcp;
        this.om = nats.om();
    }

    public record AskRequest(String question) {}
    public record AskResponse(String runId, String answer, List<String> artifacts, List<Map<String,Object>> trace) {}

    @PostMapping(value="/ask", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public AskResponse ask(@RequestBody AskRequest req) throws Exception {
        String runId = UUID.randomUUID().toString();
        List<Map<String,Object>> trace = new ArrayList<>();

        // 1) planner
        Envelope planReq = new Envelope(runId, UUID.randomUUID().toString(), "orchestrator-api", "planner-agent",
                "TASK", Map.of("question", req.question()));
        Envelope planResp = nats.request(Subjects.PLANNER, planReq, Envelope.class);
        trace.add(Map.of("service","planner-agent","type",planResp.type(),"payload",planResp.payload()));

        // 2) backlog ops
        Envelope blReq = new Envelope(runId, UUID.randomUUID().toString(), "orchestrator-api", "backlog-agent",
                "TASK", Map.of("question", req.question()));
        Envelope blResp = nats.request(Subjects.BACKLOG, blReq, Envelope.class);
        trace.add(Map.of("service","backlog-agent","type",blResp.type(),"payload",blResp.payload()));

        // 3) apply ops via MCP filesystem
        Object opsObj = blResp.payload().get("ops");
        BacklogOps ops = om.convertValue(opsObj, BacklogOps.class);

        String path = ops.filePath();
        boolean exists = mcp.get().uri("/exists/{p}", path).retrieve().body(Map.class).get("exists").equals(Boolean.TRUE);

        if (!exists && ops.ensureExists()) {
            mcp.post().uri("/files/{p}", path)
                    .contentType(MediaType.TEXT_PLAIN)
                    .body(ops.initialTemplate())
                    .retrieve().body(Map.class);
            trace.add(Map.of("service","mcp-filesystem","type","WRITE","summary","created "+path));
        }

        for (BacklogOps.Operation op : ops.operations()) {
            if (op instanceof BacklogOps.AppendMarkdown a) {
                mcp.post().uri("/files/{p}/append", path)
                        .contentType(MediaType.TEXT_PLAIN)
                        .body(a.markdown())
                        .retrieve().body(Map.class);
            }
        }
        trace.add(Map.of("service","mcp-filesystem","type","APPEND","summary","updated "+path));

        // 4) reviewer
        String content = mcp.get().uri("/files/{p}", path).retrieve().body(String.class);
        Envelope revReq = new Envelope(runId, UUID.randomUUID().toString(), "orchestrator-api", "reviewer-agent",
                "TASK", Map.of("content", content));
        Envelope revResp = nats.request(Subjects.REVIEWER, revReq, Envelope.class);
        trace.add(Map.of("service","reviewer-agent","type",revResp.type(),"payload",revResp.payload()));

        String status = String.valueOf(revResp.payload().getOrDefault("status","OK"));
        String answer = status.equals("OK")
                ? "Done. backlog.md was updated."
                : "Backlog updated, but reviewer reported issues: " + revResp.payload().get("issues");

        return new AskResponse(runId, answer, List.of("workspace/" + path), trace);
    }
}