package markflow.service;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.Pattern;
import markflow.dao.LocalStore;
import markflow.model.*;
import markflow.model.Settings.Format;

public final class Conversion {
    private final LocalStore store;
    private final Object lock = new Object();
    private volatile boolean cancelled;
    private Process running;
    private List<ProcessHandle> children = List.of();

    public Conversion(LocalStore store) { this.store = store; }

    public boolean cancelled() { return cancelled; }

    public void cancel() {
        synchronized (lock) {
            cancelled = true;
            if (running != null && running.isAlive()) {
                children = running.descendants().toList();
                children.forEach(ProcessHandle::destroyForcibly);
                running.destroyForcibly();
            }
        }
    }

    Process start(ProcessBuilder builder) throws IOException {
        synchronized (lock) {
            checkCancelled();
            running = builder.start();
            return running;
        }
    }

    void checkCancelled() {
        if (cancelled) throw new CancellationException();
    }

    private static final String OFFLINE = """
            import sys
            def local_only(event, args):
                if event in ('socket.connect', 'socket.getaddrinfo', 'socket.sendto'):
                    raise PermissionError('MarkFlow: red bloqueada')
            sys.addaudithook(local_only)
            """;

    private String execute(Path exe, Path source, Path output) throws IOException, InterruptedException {
        if (!Files.isRegularFile(exe)) {
            throw new IOException("Instala MarkItDown o selecciona markitdown.exe en Configuración.");
        }
        Path temp = Files.createTempDirectory("markflow-");
        Path log = temp.resolve("salida.txt");
        Path guard = temp.resolve("sitecustomize.py");
        try {
            Files.writeString(guard, OFFLINE);
            ProcessBuilder builder = new ProcessBuilder(exe.toString());
            if (source == null) builder.command().add("--version");
            else builder.command().addAll(List.of(source.toString(), "-o", output.toString()));
            builder.directory(temp.toFile()).redirectErrorStream(true).redirectOutput(log.toFile());
            var env = builder.environment();
            env.put("PYTHONPATH", temp.toString());
            env.put("PYTHONDONTWRITEBYTECODE", "1");
            env.put("PYTHONUTF8", "1");
            env.put("PYTHONIOENCODING", "utf-8");
            env.put("NO_PROXY", "");
            env.put("HTTPS_PROXY", "http://127.0.0.1:1");
            env.put("HTTP_PROXY", "http://127.0.0.1:1");
            start(builder);
            if (source == null && !running.waitFor(20, TimeUnit.SECONDS)) {
                cancel();
                throw new IOException("MarkItDown tardó demasiado en responder.");
            }
            int code = running.waitFor();
            checkCancelled();
            String logText = Files.readString(log);
            if (code != 0) throw new IOException(error(logText));
            return logText.strip();
        } finally {
            finishProcess();
            Files.deleteIfExists(log);
            Files.deleteIfExists(guard);
            Files.deleteIfExists(temp);
        }
    }

    void finishProcess() throws InterruptedException {
        synchronized (lock) {
            if (running != null && running.isAlive()) cancel();
            running = null;
        }
        for (ProcessHandle child : children) {
            if (child.isAlive()) {
                try {
                    child.onExit().get(5, TimeUnit.SECONDS);
                } catch (ExecutionException | TimeoutException ex) {
                    child.destroyForcibly();
                }
            }
        }
    }

    private String error(String log) {
        String lower = log.toLowerCase(Locale.ROOT);
        if (lower.contains("red bloqueada") || lower.contains("proxyerror") || lower.contains("recognize_google"))
            return "Este formato requiere un servicio externo. MarkFlow solo procesa archivos localmente.";
        if (lower.contains("password") || lower.contains("encrypted"))
            return "El archivo está protegido. Usa una copia sin contraseña.";
        if (lower.contains("missingdependency") || lower.contains("modulenotfound"))
            return "Falta una dependencia de MarkItDown para este formato.";
        if (lower.contains("permissionerror")) return "No se pudo acceder al archivo. Comprueba los permisos.";
        if (lower.contains("unsupportedformat")) return "Este formato no es compatible con MarkItDown.";
        return "MarkItDown no pudo leer el archivo. Comprueba su formato y que se abre correctamente.";
    }

    public String version(Path executable) throws IOException, InterruptedException {
        String response = execute(executable, null, null);
        var matcher = Pattern.compile("(?i)markitdown\\s+([\\w.\\-]+)").matcher(response);
        if (!matcher.find()) throw new IOException("El ejecutable no devolvió una versión válida de MarkItDown.");
        return matcher.group(1);
    }

    public Entry convert(Entry item, Settings settings) throws IOException, InterruptedException {
        checkCancelled();
        Path source = item.input();
        if (!Files.isRegularFile(source) || !Files.isReadable(source))
            throw new IOException("El archivo no existe o no se puede leer.");
        long size = Files.size(source);
        long start = System.nanoTime();
        Path raw = Files.createTempFile(store.original(item.id()).getParent(), "extraccion-", ".md");
        try {
            execute(settings.executable(), source, raw);
            String original = Files.readString(raw);
            if (original.isBlank()) throw new IOException("No se encontró texto. El archivo puede estar vacío o escaneado.");
            String result = TextTools.optimize(original, settings.options(), settings.format() == Format.TEXT);
            checkCancelled();
            Files.move(raw, store.original(item.id()));
            try {
                Path saved = export(settings.folder(), source.getFileName().toString(), settings.format(), result);
                int limit = settings.options().split() ? settings.options().limit() : 0;
                return item.saved(saved, settings.format(), size, TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start), limit);
            } catch (IOException | CancellationException ex) {
                Files.deleteIfExists(store.original(item.id()));
                throw ex;
            }
        } finally {
            Files.deleteIfExists(raw);
        }
    }

    public Path export(Path folder, String name, Format format, String text) throws IOException {
        Files.createDirectories(folder);
        int dot = name.lastIndexOf('.');
        String stem = dot > 0 ? name.substring(0, dot) : name;
        Path temp = Files.createTempFile(folder, ".markflow-", ".tmp");
        try {
            Files.writeString(temp, text);
            for (int number = 1; ; number++) {
                String suffix = number == 1 ? "" : " (" + number + ")";
                Path target = folder.resolve(stem + suffix + format.extension);
                synchronized (lock) {
                    checkCancelled();
                    try {
                        return Files.move(temp, target);
                    } catch (FileAlreadyExistsException ex) {
                        // El nombre ya está ocupado, incluso si se creó durante la conversión.
                    }
                }
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
