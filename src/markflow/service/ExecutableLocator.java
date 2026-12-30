package markflow.service;

import java.io.File;
import java.nio.file.*;
import java.util.*;

public final class ExecutableLocator {
    private ExecutableLocator() {}

    public static Path find() {
        return find(System.getenv(), Path.of(System.getProperty("user.home")));
    }

    static Path find(Map<String, String> environment, Path home) {
        List<Path> candidates = new ArrayList<>();
        add(candidates, environment.get("MARKITDOWN_EXE"), "");
        add(candidates, environment.get("VIRTUAL_ENV"), "Scripts/markitdown.exe");
        for (String folder : environment.getOrDefault("PATH", "").split(File.pathSeparator)) {
            add(candidates, folder, "markitdown.exe");
        }
        candidates.add(home.resolve(".local/bin/markitdown.exe"));
        candidates.add(home.resolve(".venv/Scripts/markitdown.exe"));
        Path standard = home.resolve("MarkFlow/.venv/Scripts/markitdown.exe");
        candidates.add(standard);
        return candidates.stream().filter(Files::isRegularFile).findFirst().orElse(standard);
    }

    private static void add(List<Path> paths, String folder, String relative) {
        if (folder == null || folder.isBlank()) return;
        try {
            Path path = Path.of(folder.strip().replace("\"", ""));
            if (path.isAbsolute()) paths.add(path.resolve(relative).normalize());
        } catch (InvalidPathException ignored) {
            // Una ruta no válida no impide comprobar las demás.
        }
    }
}
