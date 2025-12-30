package net.filecode.mcpfs;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Map;

@RestController
public class FileController {

    private final Path root;

    public FileController(@Value("${app.workspaceRoot}") String rootDir) {
        this.root = Path.of(rootDir).toAbsolutePath().normalize();
    }

    private Path safeResolve(String rel) {
        String p = rel.replace("\\", "/").trim();
        if (p.startsWith("/") || p.contains("..")) throw new IllegalArgumentException("Unsafe path");
        Path target = root.resolve(p).normalize();
        if (!target.startsWith(root)) throw new IllegalArgumentException("Escapes workspace");
        return target;
    }

    @GetMapping("/exists/{path:.+}")
    public Map<String, Object> exists(@PathVariable String path) {
        Path t = safeResolve(path);
        return Map.of("exists", Files.exists(t));
    }

    @GetMapping(value="/files/{path:.+}", produces = MediaType.TEXT_PLAIN_VALUE)
    public String read(@PathVariable String path) throws Exception {
        Path t = safeResolve(path);
        return Files.readString(t, StandardCharsets.UTF_8);
    }

    @PostMapping(value="/files/{path:.+}", consumes = MediaType.TEXT_PLAIN_VALUE)
    public Map<String, Object> write(@PathVariable String path, @RequestBody String content) throws Exception {
        if (!path.endsWith(".md")) throw new IllegalArgumentException("Only .md allowed in MVP");
        Path t = safeResolve(path);
        Files.createDirectories(t.getParent());
        Files.writeString(t, content == null ? "" : content, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        return Map.of("path", t.toString());
    }

    @PostMapping(value="/files/{path:.+}/append", consumes = MediaType.TEXT_PLAIN_VALUE)
    public Map<String, Object> append(@PathVariable String path, @RequestBody String content) throws Exception {
        if (!path.endsWith(".md")) throw new IllegalArgumentException("Only .md allowed in MVP");
        Path t = safeResolve(path);
        Files.createDirectories(t.getParent());
        Files.writeString(t, content == null ? "" : content, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        return Map.of("path", t.toString());
    }
}