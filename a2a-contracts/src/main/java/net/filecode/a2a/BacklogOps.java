package net.filecode.a2a;

import java.util.List;

public record BacklogOps(
        String filePath,            // e.g. "backlog.md"
        boolean ensureExists,
        String initialTemplate,
        List<String> appendMarkdown
) {
}