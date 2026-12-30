package markflow.model;

import java.nio.file.Path;
import java.util.*;
import markflow.model.Settings.Format;

public record MediaSettings(Path whisper, Path models, Path ffmpeg, String model, String language,
        boolean gpu, boolean timestamps, boolean clean, int limit, Format format) {
    public record Model(Path path, long bytes, boolean english) {
        public String name() { return path.getFileName().toString(); }
        public String description() {
            String name = name().toLowerCase(Locale.ROOT);
            if (name.startsWith("ggml-tiny")) return "Tiny · Más rápido, menor precisión";
            if (name.startsWith("ggml-base")) return "Base · Ligero";
            if (name.startsWith("ggml-small")) return "Small · Equilibrio entre velocidad y precisión";
            if (name.startsWith("ggml-medium")) return "Medium · Mayor precisión y consumo";
            return "Large · Mayor demanda de recursos";
        }
        @Override public String toString() {
            return String.format("%s · %.1f MiB", name().replaceFirst("^ggml-", "")
                    .replaceFirst("\\.bin$", ""), bytes / 1048576.0);
        }
    }

    public static MediaSettings defaults() {
        Path root = Path.of(System.getProperty("user.home"), "Documents", "whisper.cpp");
        Path whisper = markflow.service.ExecutableLocator.tool("WHISPER_EXE", "whisper-cli.exe",
                root.resolve("build/bin/Release/whisper-cli.exe"), root.resolve("build/bin/whisper-cli.exe"));
        Path models = Path.of(System.getenv().getOrDefault("WHISPER_MODELS", root.resolve("models").toString()));
        Path ffmpeg = markflow.service.ExecutableLocator.tool("FFMPEG_EXE", "ffmpeg.exe",
                Path.of(System.getProperty("user.home"), "ffmpeg", "bin", "ffmpeg.exe"));
        return new MediaSettings(whisper, models, ffmpeg, "", "es", false, false, true, 2000, Format.TEXT);
    }

    public MediaSettings paths(Path executable, Path directory, Path converter) {
        boolean sameModels = directory.equals(models);
        return new MediaSettings(executable, directory, converter, sameModels ? model : "", language,
                whisper.equals(executable) && gpu, timestamps, clean, limit, format);
    }

    public Path probe() { return ffmpeg.resolveSibling("ffprobe.exe"); }
    public Path player() { return ffmpeg.resolveSibling("ffplay.exe"); }
}
