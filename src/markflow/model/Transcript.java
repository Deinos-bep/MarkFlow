package markflow.model;

import java.io.IOException;
import java.util.*;
import java.util.regex.*;
import markflow.service.TextTools;

public record Transcript(List<Cue> cues) {
    public record Cue(String start, String end, String text) {
        public String stamp() { return "[" + start + " – " + end + "] "; }
        public double seconds() {
            String[] fields = start.split(":");
            return Integer.parseInt(fields[0]) * 3600 + Integer.parseInt(fields[1]) * 60 + Double.parseDouble(fields[2]);
        }
        @Override public String toString() { return start + "  " + text; }
    }

    private static final Pattern CUE = Pattern.compile(
            "(?m)^\\d+\\s*\\n(\\d+:\\d\\d:\\d\\d,\\d{3}) --> (\\d+:\\d\\d:\\d\\d,\\d{3})\\n([^\\n]+)");
    private static final Pattern STAMP = Pattern.compile("(?m)^\\[\\d+:\\d\\d:\\d\\d\\.\\d{3} – \\d+:\\d\\d:\\d\\d\\.\\d{3}] ");

    public static Transcript parse(String srt) throws IOException {
        List<Cue> segments = new ArrayList<>();
        Matcher matcher = CUE.matcher(srt.replace("\r\n", "\n"));
        while (matcher.find()) {
            segments.add(new Cue(matcher.group(1).replace(',', '.'), matcher.group(2).replace(',', '.'), matcher.group(3)));
        }
        if (segments.isEmpty()) throw new IOException("Whisper no produjo segmentos con marcas de tiempo.");
        return new Transcript(List.copyOf(segments));
    }

    public String text(boolean clean, boolean timestamps) {
        StringJoiner lines = new StringJoiner("\n");
        for (Cue cue : cues) {
            String line = clean ? TextTools.cleanSpeech(cue.text()) : cue.text();
            lines.add((timestamps ? cue.stamp() : "") + line);
        }
        return lines.toString();
    }

    public boolean hasTimestamps(String text) { return STAMP.matcher(text).lookingAt(); }

    public String timestamps(String text, boolean include) throws IOException {
        String plain = STAMP.matcher(text).replaceAll("");
        if (!include) return plain;
        String[] lines = matchLines(plain);
        for (int i = 0; i < lines.length; i++) lines[i] = cues.get(i).stamp() + lines[i];
        return String.join("\n", lines);
    }

    private String[] matchLines(String text) throws IOException {
        String[] lines = text.stripTrailing().split("\\R", -1);
        if (lines.length != cues.size() || Arrays.stream(lines).anyMatch(String::isBlank))
            throw new IOException("Mantén una línea de texto por segmento para conservar sus marcas de tiempo.");
        return lines;
    }

    public String subtitles(String text, boolean vtt) throws IOException {
        String[] lines = matchLines(timestamps(text, false));
        StringBuilder output = new StringBuilder(vtt ? "WEBVTT\n\n" : "");
        for (int i = 0; i < lines.length; i++) {
            Cue cue = cues.get(i);
            String range = cue.start() + " --> " + cue.end();
            if (!vtt) output.append(i + 1).append('\n');
            output.append(vtt ? range : range.replace('.', ',')).append('\n');
            output.append(lines[i].strip().replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")).append("\n\n");
        }
        return output.toString();
    }
}
