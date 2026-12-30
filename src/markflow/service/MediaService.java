package markflow.service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.function.*;
import java.util.regex.Pattern;
import markflow.dao.LocalStore;
import markflow.model.*;
import markflow.model.Entry.Kind;
import markflow.model.MediaSettings.Model;

public final class MediaService {
    private final LocalStore store;
    private final Conversion processes;
    private final MediaSettings settings;
    private static final Pattern PROGRESS = Pattern.compile("progress\\s*=\\s*(\\d+)%");
    private static final String FORMATS = "aac,ac3,aiff,amr,ape,asf,avi,caf,dts,eac3,flac,flv,m4v,matroska,webm,"
            + "mov,mp4,m4a,3gp,3g2,mj2,mp3,mpeg,mpegts,ogg,opus,rm,tta,wav,wv";

    public MediaService(LocalStore store, Conversion processes, MediaSettings settings) {
        this.store = store;
        this.processes = processes;
        this.settings = settings;
    }

    private void run(List<String> args, Consumer<String> output, String error) throws IOException, InterruptedException {
        ProcessBuilder builder = new ProcessBuilder(args).redirectErrorStream(true);
        Process process = processes.start(builder);
        try (var reader = process.inputReader(StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) output.accept(line);
            int code = process.waitFor();
            processes.checkCancelled();
            if (code != 0) throw new IOException(error);
        } finally {
            processes.finishProcess();
        }
    }

    private List<String> input(Path tool, Path file) throws IOException {
        if (!Files.isRegularFile(tool)) throw new IOException("Configura " + tool.getFileName() + " en Configuración.");
        if (!Files.isRegularFile(file) || file.toString().startsWith("\\\\"))
            throw new IOException("Selecciona un archivo local disponible.");
        return new ArrayList<>(List.of(tool.toString(), "-v", "error", "-protocol_whitelist", "file",
                "-format_whitelist", FORMATS));
    }

    public Entry inspect(Entry item) throws IOException, InterruptedException {
        List<String> args = input(settings.probe(), item.input());
        args.addAll(List.of("-show_entries", "stream=codec_type:stream_disposition=attached_pic:format=duration",
                "-of", "default=noprint_wrappers=1", "-i", item.input().toString()));
        List<String> lines = new ArrayList<>();
        run(args, lines::add, "FFprobe no pudo leer el archivo. Revisa el formato y la ruta de FFmpeg.");
        boolean video = false;
        boolean videoStream = false;
        long duration = -1;
        for (String line : lines) {
            if (line.startsWith("codec_type=")) videoStream = line.equals("codec_type=video");
            if (videoStream && line.equals("DISPOSITION:attached_pic=0")) video = true;
            if (line.startsWith("duration=") && !line.endsWith("N/A")) {
                try {
                    duration = Math.round(Double.parseDouble(line.substring(9)) * 1000);
                } catch (NumberFormatException ignored) {
                    // Algunos contenedores no declaran una duración.
                }
            }
        }
        if (!lines.contains("codec_type=audio")) throw new IOException("El archivo no contiene una pista de audio.");
        return item.mediaInfo(video ? Kind.VIDEO : Kind.AUDIO, duration);
    }

    public Entry transcribe(Entry item, Path folder, String prompt, BiConsumer<Integer, String> progress)
            throws IOException, InterruptedException {
        MediaCatalog catalog = MediaCatalog.scan(settings);
        if (!catalog.missing().isBlank()) throw new IOException(catalog.missing());
        Model model = catalog.selected(settings.model());
        if (!settings.model().isBlank() && !model.name().equals(settings.model()))
            throw new IOException("El modelo seleccionado ya no está disponible. Selecciona otro.");
        if (settings.gpu() && !catalog.gpu()) throw new IOException("GPU no disponible. Selecciona CPU.");
        long started = System.nanoTime();
        Path directory = Files.createTempDirectory("markflow-audio-");
        Path wav = directory.resolve("audio.wav");
        Path output = directory.resolve("transcript");
        Path srt = directory.resolve("transcript.srt");
        Path txt = directory.resolve("transcript.txt");
        try {
            List<String> args = input(settings.ffmpeg(), item.input());
            args.addAll(List.of("-nostdin", "-progress", "pipe:1", "-i", item.input().toString(), "-map", "0:a:0",
                    "-vn", "-ac", "1", "-ar", "16000", "-c:a", "pcm_s16le", "-y", wav.toString()));
            progress.accept(item.duration() > 0 ? 0 : -1, "Extrayendo audio");
            run(args, line -> {
                if (line.startsWith("out_time_us=") && item.duration() > 0 && !line.endsWith("N/A")) {
                    long microseconds = Long.parseLong(line.substring(12));
                    int percent = (int) Math.clamp(microseconds / (item.duration() * 10.0), 0, 100);
                    progress.accept(percent, "Extrayendo audio");
                }
            }, "FFmpeg no pudo extraer el audio. Comprueba el archivo y sus pistas.");
            progress.accept(100, "Extrayendo audio");
            String language = model.english() ? "en" : settings.language();
            args = new ArrayList<>(List.of(settings.whisper().toString(), "-m", model.path().toString(),
                    "-l", language, "-f", wav.toString(), "-pp", "-otxt", "-osrt", "-of", output.toString()));
            if (!settings.gpu()) args.add("-ng");
            if (!prompt.isBlank()) args.addAll(List.of("--prompt", prompt));
            progress.accept(0, "Transcribiendo");
            boolean[] gpuActive = {false};
            run(args, line -> {
                var match = PROGRESS.matcher(line);
                if (match.find()) progress.accept(Integer.parseInt(match.group(1)), "Transcribiendo");
                if (line.contains("whisper_backend_init_gpu: using ") || line.contains("using CUDA"))
                    gpuActive[0] = true;
            }, "Whisper no pudo transcribir. Revisa el modelo, la memoria disponible y el idioma.");
            if (settings.gpu() && !gpuActive[0])
                throw new IOException("Whisper no confirmó la aceleración por GPU. Selecciona CPU.");
            processes.checkCancelled();
            if (!Files.isRegularFile(txt) || !Files.isRegularFile(srt))
                throw new IOException("Whisper no generó los archivos de transcripción.");
            long originalBytes = Files.size(item.input());
            String original = Files.readString(txt);
            if (original.isBlank()) throw new IOException("No se detectó voz en la grabación.");
            Transcript transcript = Transcript.parse(Files.readString(srt));
            String text = transcript.text(settings.clean(), settings.timestamps());
            Path raw = store.original(item.id());
            Path timing = store.timings(item.id());
            try {
                Files.copy(txt, raw);
                Files.copy(srt, timing);
                Path file = processes.export(folder, item.input().getFileName().toString(), settings.format(), text);
                return item.saved(file, settings.format(), originalBytes,
                        (System.nanoTime() - started) / 1000000, settings.limit());
            } catch (IOException | RuntimeException ex) {
                Files.deleteIfExists(raw);
                Files.deleteIfExists(timing);
                throw ex;
            }
        } finally {
            Files.deleteIfExists(wav);
            Files.deleteIfExists(txt);
            Files.deleteIfExists(srt);
            Files.deleteIfExists(directory);
        }
    }

    public void play(Entry item, double seconds) throws IOException, InterruptedException {
        List<String> args = input(settings.player(), item.input());
        args.addAll(List.of("-nodisp", "-autoexit", "-vn", "-ss", Double.toString(seconds), "-i", item.input().toString()));
        run(args, line -> {}, "FFplay no pudo reproducir el archivo. Comprueba la salida de audio.");
    }
}
