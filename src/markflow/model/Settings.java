package markflow.model;

import java.nio.file.Path;

public record Settings(Path executable, Path folder, Format format, Theme theme, Options options, MediaSettings media) {
    public Settings(Path executable, Path folder, Format format, Theme theme, Options options) {
        this(executable, folder, format, theme, options, MediaSettings.defaults());
    }
    public enum Format {
        MARKDOWN("Markdown (.md)", ".md"), TEXT("Texto plano (.txt)", ".txt"),
        SRT("Subtítulos (.srt)", ".srt"), VTT("Subtítulos (.vtt)", ".vtt");
        public static Format[] textFormats() { return new Format[]{MARKDOWN, TEXT}; }
        public boolean subtitles() { return this == SRT || this == VTT; }
        private final String label;
        public final String extension;
        Format(String label, String extension) {
            this.label = label;
            this.extension = extension;
        }
        @Override public String toString() { return label; }
    }

    public enum Theme {
        SYSTEM("Sistema"), LIGHT("Claro"), DARK("Oscuro");
        private final String label;
        Theme(String label) { this.label = label; }
        @Override public String toString() { return label; }
    }

    public record Options(boolean spaces, boolean blanks, boolean characters, boolean titles,
                          boolean tables, boolean code, boolean split, int limit) {
        public static Options defaults() {
            return new Options(false, false, false, true, true, true, false, 2000);
        }
    }

    public static Settings defaults() {
        return new Settings(markflow.service.ExecutableLocator.find(),
                Path.of(System.getProperty("user.home"), "MarkFlow", "Resultados"),
                Format.MARKDOWN, Theme.SYSTEM, Options.defaults());
    }

    public Settings output(Path folder, Format format, Options options) {
        return new Settings(executable, folder, format, theme, options, media);
    }

    public Settings media(MediaSettings next) {
        return new Settings(executable, folder, format, theme, options, next);
    }
}
