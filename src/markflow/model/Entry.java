package markflow.model;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.UUID;
import markflow.model.Settings.Format;

public record Entry(UUID id, Path input, LocalDateTime time, Format format, State state,
                    Path result, long bytes, long millis, String message, int limit, Kind kind, long duration) {
    public enum Kind { DOCUMENT, AUDIO, VIDEO }
    public boolean media() { return kind != Kind.DOCUMENT; }

    public String length() {
        if (duration < 0) return "—";
        long seconds = (duration + 500) / 1000;
        return String.format("%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
    }

    public enum State {
        QUEUED("Pendiente"), RUNNING("En curso"), DONE("Completado"),
        ERROR("Error"), CANCELLED("Cancelado");
        private final String label;
        State(String label) { this.label = label; }
        @Override public String toString() { return label; }
    }

    public static Entry queued(Path path, Format format) {
        return queued(path, format, Kind.DOCUMENT);
    }

    public static Entry queued(Path path, Format format, Kind kind) {
        return new Entry(UUID.randomUUID(), path, LocalDateTime.now(), format,
                State.QUEUED, null, 0, 0, "", 0, kind, -1);
    }

    public Entry mediaInfo(Kind type, long durationMillis) {
        return new Entry(id, input, time, format, state, result, bytes, millis, message, limit, type, durationMillis);
    }

    public Entry status(State next, String message) {
        return new Entry(id, input, LocalDateTime.now(), format, next, null, bytes, millis, message, 0, kind, duration);
    }

    public Entry saved(Path file, Format kind, long size, long duration, int tokenLimit) {
        return new Entry(id, input, LocalDateTime.now(), kind, State.DONE, file, size, duration, "", tokenLimit, this.kind, this.duration);
    }
}
