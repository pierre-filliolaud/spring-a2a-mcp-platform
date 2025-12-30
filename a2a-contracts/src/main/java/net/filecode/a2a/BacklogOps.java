package net.filecode.a2a;

import java.util.List;

public record BacklogOps(
        String filePath,            // e.g. "backlog.md"
        boolean ensureExists,
        String initialTemplate,
        List<Operation> operations
) {
    public sealed interface Operation permits AppendMarkdown {}

    public record AppendMarkdown(String markdown) implements Operation {}
}