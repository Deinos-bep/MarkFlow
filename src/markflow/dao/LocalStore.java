package markflow.dao;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.*;
import markflow.model.*;
import markflow.model.Settings.*;

public final class LocalStore {
    private final Path root;
    private final Path preferences;
    private final Path history;

    public LocalStore(Path root) throws IOException {
        this.root = Files.createDirectories(root);
        preferences = root.resolve("preferencias.properties");
        history = Files.createDirectories(root.resolve("historial"));
    }

    private Properties read(Path path) throws IOException {
        Properties properties = new Properties();
        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path)) {
                properties.load(reader);
            }
        }
        return properties;
    }

    private void write(Path path, Properties properties) throws IOException {
        Path temporary = Files.createTempFile(path.getParent(), "markflow-", ".tmp");
        try {
            try (Writer writer = Files.newBufferedWriter(temporary)) {
                properties.store(writer, "MarkFlow");
            }
            Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    public Settings load() throws IOException {
        Settings defaults = Settings.defaults();
        Properties p = read(preferences);
        try {
            Options o = new Options(flag(p, "spaces", false), flag(p, "blanks", false),
                    flag(p, "characters", false), flag(p, "titles", true), flag(p, "tables", true),
                    flag(p, "code", true), flag(p, "split", false), Integer.parseInt(p.getProperty("limit", "2000")));
            return new Settings(Path.of(p.getProperty("exe", defaults.executable().toString())),
                    Path.of(p.getProperty("folder", defaults.folder().toString())),
                    Format.valueOf(p.getProperty("format", "MARKDOWN")),
                    Theme.valueOf(p.getProperty("theme", "SYSTEM")), o);
        } catch (IllegalArgumentException ex) {
            return defaults;
        }
    }

    private boolean flag(Properties p, String key, boolean fallback) {
        return Boolean.parseBoolean(p.getProperty(key, Boolean.toString(fallback)));
    }

    public void save(Settings settings) throws IOException {
        Properties p = new Properties();
        p.setProperty("exe", settings.executable().toString());
        p.setProperty("folder", settings.folder().toString());
        p.setProperty("format", settings.format().name());
        p.setProperty("theme", settings.theme().name());
        Options o = settings.options();
        p.setProperty("spaces", Boolean.toString(o.spaces()));
        p.setProperty("blanks", Boolean.toString(o.blanks()));
        p.setProperty("characters", Boolean.toString(o.characters()));
        p.setProperty("titles", Boolean.toString(o.titles()));
        p.setProperty("tables", Boolean.toString(o.tables()));
        p.setProperty("code", Boolean.toString(o.code()));
        p.setProperty("split", Boolean.toString(o.split()));
        p.setProperty("limit", Integer.toString(o.limit()));
        write(preferences, p);
    }

    public Path original(UUID id) {
        return history.resolve(id + ".original");
    }

    private Path record(UUID id) {
        return history.resolve(id + ".properties");
    }

    public void save(Entry entry) throws IOException {
        Properties p = new Properties();
        p.setProperty("input", entry.input().toString());
        p.setProperty("time", entry.time().toString());
        p.setProperty("format", entry.format().name());
        p.setProperty("state", entry.state().name());
        p.setProperty("result", entry.result() == null ? "" : entry.result().toString());
        p.setProperty("bytes", Long.toString(entry.bytes()));
        p.setProperty("millis", Long.toString(entry.millis()));
        p.setProperty("message", entry.message());
        p.setProperty("limit", Integer.toString(entry.limit()));
        write(record(entry.id()), p);
    }

    public List<Entry> entries() throws IOException {
        List<Entry> items = new ArrayList<>();
        try (var files = Files.newDirectoryStream(history, "*.properties")) {
            for (Path file : files) {
                try {
                    String name = file.getFileName().toString();
                    UUID id = UUID.fromString(name.substring(0, name.indexOf('.')));
                    Properties p = read(file);
                    String result = p.getProperty("result");
                    items.add(new Entry(id, Path.of(p.getProperty("input")), LocalDateTime.parse(p.getProperty("time")),
                            Format.valueOf(p.getProperty("format")), Entry.State.valueOf(p.getProperty("state")),
                            result.isEmpty() ? null : Path.of(result), Long.parseLong(p.getProperty("bytes")),
                            Long.parseLong(p.getProperty("millis")), p.getProperty("message"),
                            Integer.parseInt(p.getProperty("limit"))));
                } catch (RuntimeException ex) {
                    // Un registro dañado no impide consultar los demás.
                }
            }
        }
        items.sort(Comparator.comparing(Entry::time).reversed());
        return items;
    }

    public void clear() throws IOException {
        for (Entry entry : entries()) {
            Files.deleteIfExists(record(entry.id()));
            Files.deleteIfExists(original(entry.id()));
        }
    }
}
