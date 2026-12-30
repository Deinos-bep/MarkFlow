package markflow.controller;

import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Clipboard;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import javax.swing.*;
import markflow.dao.LocalStore;
import markflow.model.*;
import markflow.model.Entry.State;
import markflow.model.Settings.*;
import markflow.service.*;
import markflow.view.Window;

public final class AppController {
    private final LocalStore store;
    private final Clipboard clipboard;
    private final List<Entry> documents = new ArrayList<>();
    private final List<Entry> recordings = new ArrayList<>();
    private List<Entry> queue = documents;
    private MediaCatalog catalog;
    private Conversion playback;
    private final List<Entry> history;
    private final Window view;
    private Settings settings;
    private Conversion task;
    private boolean closing;
    private boolean batchActive;
    private String version = "Sin verificar";

    public AppController(LocalStore store) throws IOException {
        this(store, Toolkit.getDefaultToolkit().getSystemClipboard());
    }

    public AppController(LocalStore store, Clipboard clipboard) throws IOException {
        this.store = store;
        this.clipboard = clipboard;
        settings = store.load();
        history = store.entries();
        catalog = MediaCatalog.scan(settings.media());
        view = new Window(this);
    }

    public void start() {
        view.display();
        verify(settings.executable());
    }

    public Settings settings() { return settings; }
    public List<Entry> queue() { return List.copyOf(queue); }
    public boolean media() { return queue == recordings; }
    public void selectModule(boolean media) {
        if (busy()) return;
        queue = media ? recordings : documents;
        if (media) catalog = MediaCatalog.scan(settings.media());
    }

    public MediaCatalog catalog() { return catalog; }
    public void refreshCatalog() { catalog = MediaCatalog.scan(settings.media()); }
    public List<Entry> history() { return List.copyOf(history); }
    public boolean busy() { return task != null; }
    public boolean converting() { return busy() && batchActive; }
    public String version() { return version; }

    public void update(Settings next) {
        if (busy()) return;
        try {
            store.save(next);
            boolean changeTheme = settings.theme() != next.theme();
            boolean changeExecutable = !settings.executable().equals(next.executable());
            if (!settings.media().equals(next.media())) catalog = MediaCatalog.scan(next.media());
            settings = next;
            if (changeTheme) view.rebuild();
            view.refresh();
            if (changeExecutable) verify(next.executable());
        } catch (IOException e) {
            view.error("No se pudieron guardar las preferencias. Comprueba los permisos de la carpeta de MarkFlow.");
        }
    }

    private abstract class Work<T> extends SwingWorker<T, Entry> {
        final Conversion service = new Conversion(store);
        Work() {
            task = service;
            view.refresh();
        }
        abstract void finish(T data);
        @Override protected void done() {
            task = null;
            if (closing) {
                view.dispose();
                return;
            }
            try {
                finish(get());
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            } catch (ExecutionException ex) {
                view.error(message(ex.getCause()));
            }
            view.refresh();
        }
    }

    private String message(Throwable error) {
        if (error instanceof AccessDeniedException) return "Acceso denegado. Comprueba los permisos de la carpeta.";
        if (error instanceof NoSuchFileException) return "No se encontró el archivo. Comprueba si se movió o eliminó.";
        if (error instanceof FileSystemException) return "No se pudo acceder a la ruta. Revisa el nombre y la carpeta de destino.";
        if (error instanceof IOException && error.getMessage() != null && !error.getMessage().contains("CreateProcess"))
            return error.getMessage();
        return "No se pudo completar la operación. Comprueba la ruta, los permisos y la instalación de MarkItDown.";
    }

    public void verify(Path executable) {
        if (busy()) return;
        version = "Verificando…";
        new Work<String>() {
            @Override protected String doInBackground() {
                try {
                    return "MarkItDown " + service.version(executable) + " · Disponible";
                } catch (Exception e) {
                    return message(e);
                }
            }
            @Override void finish(String result) {
                version = result;
                if (!result.endsWith("Disponible")) view.notice(result);
            }
        }.execute();
    }

    public void add(List<Path> files) {
        if (busy()) return;
        boolean ignored = false;
        for (Path file : files) {
            Path path = file.toAbsolutePath().normalize();
            if (!Files.isRegularFile(path)) {
                ignored = true;
            } else if (queue.stream().noneMatch(item -> item.input().equals(path))) {
                queue.add(media() ? Entry.queued(path, settings.media().format(), Entry.Kind.AUDIO)
                        : Entry.queued(path, settings.format()));
            }
        }
        view.refresh();
        if (ignored) view.notice("Selecciona archivos individuales. Las carpetas se omiten.");
        if (media() && catalog.probe()) inspect();
    }

    private void inspect() {
        List<Entry> pending = queue.stream().filter(e -> e.state() == State.QUEUED && e.duration() < 0).toList();
        if (pending.isEmpty()) return;
        new Work<Void>() {
            @Override protected Void doInBackground() {
                MediaService media = new MediaService(store, service, settings.media());
                for (Entry item : pending) {
                    if (service.cancelled()) break;
                    try {
                        publish(media.inspect(item));
                    } catch (Exception ex) {
                        publish(item.status(Entry.State.ERROR, message(ex)));
                    }
                }
                return null;
            }
            @Override protected void process(List<Entry> changes) {
                for (Entry change : changes) queue.replaceAll(e -> e.id().equals(change.id()) ? change : e);
                view.refresh();
            }
            @Override void finish(Void unused) {}
        }.execute();
    }

    public void remove(int index) {
        if (!busy() && index >= 0) {
            queue.remove(index);
            view.refresh();
        }
    }

    public void clearQueue() {
        if (!busy()) {
            queue.clear();
            view.refresh();
        }
    }

    public void convert() { convert(""); }

    public void convert(String prompt) {
        if (busy() || queue.isEmpty()) return;
        Settings current = settings;
        boolean transcribing = media();
        if (transcribing && !catalog.missing().isEmpty()) {
            view.error(catalog.missing());
            return;
        }
        queue.replaceAll(item -> Entry.queued(item.input(), transcribing ? current.media().format() : current.format(),
                item.kind()).mediaInfo(item.kind(), item.duration()));
        List<Entry> batch = queue();
        Map<UUID, Integer> positions = new HashMap<>();
        for (int i = 0; i < batch.size(); i++) positions.put(batch.get(i).id(), i);
        view.progress(0, batch.size(), "Preparando…");
        batchActive = true;
        new Work<Integer>() {
            @Override protected Integer doInBackground() {
                int failures = 0;
                MediaService media = new MediaService(store, service, current.media());
                for (Entry item : batch) {
                    if (service.cancelled()) break;
                    publish(item.status(Entry.State.RUNNING, ""));
                    Entry result;
                    try {
                        if (transcribing) {
                            Entry inspected = media.inspect(item);
                            int index = positions.get(item.id());
                            publish(inspected.status(Entry.State.RUNNING, ""));
                            result = media.transcribe(inspected, current.folder(), prompt, (percent, phase) ->
                                SwingUtilities.invokeLater(() -> view.mediaProgress(index, batch.size(), percent, phase)));
                        } else result = service.convert(item, current);
                    } catch (Exception ex) {
                        if (service.cancelled()) result = item.status(Entry.State.CANCELLED, "Proceso cancelado.");
                        else {
                            result = item.status(Entry.State.ERROR, message(ex));
                            failures++;
                        }
                    }
                    try {
                        store.save(result);
                    } catch (IOException ex) {
                        SwingUtilities.invokeLater(() -> view.notice("No se pudo guardar el historial local."));
                    }
                    publish(result);
                }
                return failures;
            }

            @Override protected void process(List<Entry> changes) {
                for (Entry change : changes) {
                    int index = positions.get(change.id());
                    queue.set(index, change);
                    boolean active = change.state() == Entry.State.RUNNING;
                    if (!active) history.add(0, change);
                    view.progress(index + (active ? 0 : 1), batch.size(),
                            active ? (transcribing ? "Transcribiendo " : "Convirtiendo ") + change.input().getFileName()
                                    : change.message());
                }
                view.refresh();
            }

            @Override void finish(Integer failures) {
                batchActive = false;
                int done = 0;
                for (int i = 0; i < queue.size(); i++) {
                    Entry item = queue.get(i);
                    if (item.state() == Entry.State.QUEUED) queue.set(i, item.status(Entry.State.CANCELLED, "Cancelado antes de iniciar."));
                    if (item.state() == Entry.State.DONE) done++;
                }
                String summary = service.cancelled() ? "Proceso cancelado" : done + " de " + batch.size() + " completados";
                if (failures > 0) summary += " · " + failures + " con error";
                view.progress(done + failures, batch.size(), summary);
                if (done == 1 && batch.size() == 1 && !service.cancelled()) open(queue.getFirst());
            }
        }.execute();
    }

    public void cancel() {
        if (task != null) task.cancel();
    }

    public void clearHistory() {
        if (busy()) return;
        try {
            store.clear();
            history.clear();
            documents.removeIf(e -> e.state() != State.QUEUED);
            recordings.removeIf(e -> e.state() != State.QUEUED);
            view.refresh();
        } catch (IOException ex) {
            view.error("No se pudo borrar el historial. Comprueba los permisos.");
        }
    }

    public void open(Entry item) {
        if (busy()) return;
        if (item.state() != State.DONE) {
            if (!item.message().isBlank()) view.error(item.message());
            return;
        }
        record Result(String text, String original, Transcript transcript) {}
        new Work<Result>() {
            @Override protected Result doInBackground() throws IOException {
                Path raw = store.original(item.id());
                Transcript transcript = item.media() ? Transcript.parse(Files.readString(store.timings(item.id()))) : null;
                return new Result(Files.readString(item.result()), Files.exists(raw) ? Files.readString(raw) : null, transcript);
            }
            @Override void finish(Result contents) {
                view.result(item, contents.text(), contents.original(), contents.transcript());
            }
        }.execute();
    }

    public void saveAs(Entry item, Path folder, Format format, String content) {
        if (busy()) return;
        new Work<Entry>() {
            @Override protected Entry doInBackground() throws IOException {
                String text = content;
                if (format.subtitles()) {
                    if (!item.media()) throw new IOException("Solo las transcripciones admiten subtítulos.");
                    var transcript = Transcript.parse(Files.readString(store.timings(item.id())));
                    text = transcript.subtitles(content, format == Format.VTT);
                } else if (format == Format.TEXT && !item.media()) {
                    text = TextTools.optimize(content, Options.defaults(), true);
                }
                Path file = service.export(folder, item.input().getFileName().toString(), format, text);
                if (format.subtitles()) {
                    SwingUtilities.invokeLater(() -> view.notice("Subtítulos guardados en " + file.getFileName()));
                    return null;
                }
                Entry saved = item.saved(file, format, item.bytes(), item.millis(), item.limit());
                store.save(saved);
                return saved;
            }
            @Override void finish(Entry saved) {
                if (saved == null) return;
                history.removeIf(e -> e.id().equals(item.id()));
                history.add(0, saved);
                List<Entry> items = item.media() ? recordings : documents;
                items.replaceAll(e -> e.id().equals(item.id()) ? saved : e);
                view.saved(saved);
            }
        }.execute();
    }

    public void play(Entry item, double seconds) {
        stopPlayback();
        Conversion player = new Conversion(store);
        playback = player;
        MediaService media = new MediaService(store, player, settings.media());
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws Exception {
                media.play(item, seconds);
                return null;
            }
            @Override protected void done() {
                if (playback != player) return;
                playback = null;
                try {
                    get();
                    view.notice("Reproducción finalizada.");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    view.error(message(ex.getCause()));
                }
            }
        }.execute();
    }

    public void stopPlayback() {
        if (playback != null) playback.cancel();
        playback = null;
    }

    public void copy(String text) {
        try {
            clipboard.setContents(new StringSelection(text), null);
            view.notice("Contenido copiado al portapapeles.");
        } catch (IllegalStateException e) {
            view.error("El portapapeles está ocupado. Vuelve a intentarlo.");
        }
    }

    public void folder(Path path) {
        try {
            if (!Files.isDirectory(path)) {
                view.error("La carpeta aún no existe. Selecciona otra carpeta o convierte un archivo para crearla.");
                return;
            }
            Desktop.getDesktop().open(path.toFile());
        } catch (IOException | UnsupportedOperationException e) {
            view.error("No se pudo abrir la carpeta. Comprueba que está disponible.");
        }
    }

    public void close() {
        closing = true;
        stopPlayback();
        if (busy()) {
            view.setVisible(false);
            cancel();
        } else view.dispose();
    }
}
