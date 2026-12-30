package markflow.model;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.UUID;
import markflow.model.Settings.Format;

public record Entry(UUID id, Path input, LocalDateTime time, Format format, State state,
                    Path result, long bytes, long millis, String message, int limit) {
    public enum State {
        QUEUED("Pendiente"), RUNNING("Convirtiendo"), DONE("Completado"),
        ERROR("Error"), CANCELLED("Cancelado");
        private final String label;
        State(String label) { this.label = label; }
        @Override public String toString() { return label; }
    }

    public static Entry queued(Path path, Format format) {
        return new Entry(UUID.randomUUID(), path, LocalDateTime.now(), format,
                State.QUEUED, null, 0, 0, "", 0);
    }

    public Entry status(State next, String message) {
        return new Entry(id, input, LocalDateTime.now(), format, next, null, bytes, millis, message, 0);
    }

    public Entry saved(Path file, Format kind, long size, long duration, int tokenLimit) {
        return new Entry(id, input, LocalDateTime.now(), kind, State.DONE, file, size, duration, "", tokenLimit);
    }
}
