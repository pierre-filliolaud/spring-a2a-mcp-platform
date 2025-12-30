package net.filecode.a2a;

import java.util.Map;

public record Envelope(
        String runId,
        String messageId,
        String from,
        String to,
        String type,                // TASK | PLAN | OPS | REVIEW | ERROR
        Map<String, Object> payload
) {}