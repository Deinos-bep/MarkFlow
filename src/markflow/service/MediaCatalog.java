package markflow.service;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;
import markflow.model.MediaSettings;
import markflow.model.MediaSettings.Model;

public record MediaCatalog(List<Model> models, boolean gpu, boolean whisper, boolean ffmpeg, boolean probe, boolean player) {
    private static final Pattern NAME = Pattern.compile(
            "ggml-(tiny|base|small|medium|large(?:-v[123])?)(?:\\.en)?(?:-turbo)?(?:-q[0-9]+_[a-z0-9]+)?\\.bin",
            Pattern.CASE_INSENSITIVE);

    public static MediaCatalog scan(MediaSettings settings) {
        List<Model> found = new ArrayList<>();
        if (Files.isDirectory(settings.models())) {
            try (var files = Files.newDirectoryStream(settings.models())) {
                for (Path path : files) {
                    String name = path.getFileName().toString();
                    if (!NAME.matcher(name).matches() || !Files.isRegularFile(path)) continue;
                    try (var file = Files.newInputStream(path)) {
                        long size = Files.size(path);
                        // Los archivos de prueba de Whisper incluyen cabeceras sin pesos útiles.
                        if (size < 1000000 || !Arrays.equals(file.readNBytes(4), new byte[]{'l','m','g','g'})) continue;
                        found.add(new Model(path, size, name.toLowerCase(Locale.ROOT).contains(".en")));
                    } catch (IOException ignored) {
                        // Un modelo inaccesible no bloquea el resto del catálogo.
                    }
                }
            } catch (IOException ignored) {
                // La interfaz indica que no hay modelos disponibles.
            }
        }
        found.sort(Comparator.comparingLong(Model::bytes));
        Path dir = settings.whisper().getParent();
        Path system = Path.of(System.getenv().getOrDefault("SystemRoot", "C:/Windows"), "System32");
        boolean accelerated = dir != null && Files.isRegularFile(dir.resolve("ggml.dll"))
                && ((Files.isRegularFile(dir.resolve("ggml-cuda.dll")) && Files.isRegularFile(system.resolve("nvcuda.dll")))
                    || (Files.isRegularFile(dir.resolve("ggml-vulkan.dll")) && Files.isRegularFile(system.resolve("vulkan-1.dll"))));
        return new MediaCatalog(List.copyOf(found), accelerated, Files.isRegularFile(settings.whisper()),
                Files.isRegularFile(settings.ffmpeg()), Files.isRegularFile(settings.probe()), Files.isRegularFile(settings.player()));
    }

    public String missing() {
        if (!whisper) return "Instala Whisper.cpp o selecciona whisper-cli.exe en Configuración.";
        if (!ffmpeg || !probe) return "Instala FFmpeg o selecciona ffmpeg.exe junto a ffprobe.exe en Configuración.";
        if (models.isEmpty()) return "Selecciona un directorio con modelos GGML de Whisper en Configuración.";
        return "";
    }

    public Model selected(String name) {
        return models.stream().filter(m -> m.name().equals(name)).findFirst()
                .orElseGet(() -> models.stream().filter(m -> m.name().equals("ggml-small.bin")).findFirst()
                        .orElse(models.isEmpty() ? null : models.getFirst()));
    }
}
