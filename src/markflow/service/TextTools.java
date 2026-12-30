package markflow.service;

import java.util.*;
import java.util.regex.*;
import markflow.model.Settings.Options;

public final class TextTools {
    private TextTools() {}

    private static final Pattern WORDS = Pattern.compile("[\\p{L}\\p{N}]+(?:['’_-][\\p{L}\\p{N}]+)*");
    private static final Pattern TOKENS = Pattern.compile("[\\p{L}\\p{M}\\p{N}]{1,4}|[^\\s\\p{Z}]");
    private static final Pattern HEADING = Pattern.compile("^\\s{0,3}#{1,6}\\s+");
    private static final Pattern FENCE = Pattern.compile("^\\s{0,3}(\\x60{3,}|~{3,}).*");
    private static final Pattern TABLE_RULE = Pattern.compile("^\\s*\\|?\\s*:?-{3,}:?(?:\\s*\\|\\s*:?-{3,}:?)*\\s*\\|?\\s*$");
    private static final Pattern INLINE = Pattern.compile(
            "!?\\[([^\\]]*)\\]\\([^\\n)]*\\)|(\\x60[^\\x60\\n]+\\x60|\\*\\*.+?\\*\\*|__.+?__|~~.+?~~|\\*[^*\\n]+\\*|(?<!\\w)_[^_\\n]+_(?!\\w))");

    public record Stats(long words, int characters, long tokens) {}
    public static String cleanSpeech(String text) {
        return text.strip().replaceAll("[\\s\\p{Z}]+", " ");
    }

    public static Stats stats(String text) {
        return new Stats(WORDS.matcher(text).results().count(), text.codePointCount(0, text.length()),
                TOKENS.matcher(text).results().count());
    }

    public static List<String> chunks(String text, int limit) {
        if (limit <= 0) return List.of(text);
        List<String> parts = new ArrayList<>();
        Matcher tokens = TOKENS.matcher(text);
        int start = 0;
        int count = 0;
        while (tokens.find()) {
            if (count == limit) {
                parts.add(text.substring(start, tokens.start()));
                start = tokens.start();
                count = 0;
            }
            count++;
        }
        parts.add(text.substring(start));
        return parts;
    }

    private static String inline(String text, boolean html) {
        Matcher match = INLINE.matcher(text);
        StringBuilder output = new StringBuilder();
        int start = 0;
        while (match.find()) {
            String preceding = text.substring(start, match.start());
            output.append(html ? escape(preceding) : preceding);
            String markup = match.group(2);
            if (markup == null) {
                output.append(html ? escape(match.group(1)) : match.group(1));
            } else {
                int length = markup.startsWith("**") || markup.startsWith("__") || markup.startsWith("~~") ? 2 : 1;
                String content = markup.substring(length, markup.length() - length);
                if (html) {
                    String tag = markup.charAt(0) == 96 ? "code" : markup.startsWith("~") ? "s" : length == 2 ? "b" : "i";
                    output.append("<").append(tag).append(">").append(escape(content)).append("</").append(tag).append(">");
                } else {
                    output.append(content);
                }
            }
            start = match.end();
        }
        String rest = text.substring(start);
        return output.append(html ? escape(rest) : rest).toString();
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String[] cells(String row) {
        return row.strip().replaceFirst("^\\|", "").replaceFirst("\\|$", "").split("(?<!\\\\)\\|", -1);
    }

    private static boolean tableHeader(String[] lines, int i) {
        return i + 1 < lines.length && lines[i].contains("|") && TABLE_RULE.matcher(lines[i + 1]).matches();
    }

    public static String optimize(String original, Options options, boolean plain) {
        String[] lines = original.split("\\R", -1);
        StringBuilder output = new StringBuilder();
        String fence = null;
        boolean table = false;
        boolean blank = false;
        boolean first = true;
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            Matcher delimiter = FENCE.matcher(line);
            if (delimiter.matches() && (fence == null || line.strip().startsWith(fence))) {
                fence = fence == null ? delimiter.group(1) : null;
                if (plain || !options.code()) continue;
            } else if (fence == null) {
                table = tableHeader(lines, i) || (table && line.contains("|"));
                boolean title = HEADING.matcher(line).find();
                if (table && (plain || !options.tables())) {
                    if (TABLE_RULE.matcher(line).matches()) continue;
                    line = String.join("\t", Arrays.stream(cells(line)).map(String::strip).toList());
                }
                if (plain || !options.titles()) line = HEADING.matcher(line).replaceFirst("");
                if (plain) {
                    line = inline(line, false).replaceFirst("^\\s*>\\s?", "")
                            .replaceFirst("^\\s*[-*+]\\s+", "• ");
                }
                if (!(table && options.tables() && !plain) && !(title && options.titles() && !plain)) {
                    if (options.characters()) line = line.replaceAll("[\\p{Cc}&&[^\\t]]|[\\u200B\\uFEFF\\u00AD]", "");
                    if (options.spaces()) line = line.strip().replaceAll(" {2,}", " ");
                }
                if (options.blanks() && blank && line.isBlank()) continue;
            }
            if (!first) output.append('\n');
            first = false;
            output.append(line);
            blank = line.isBlank();
        }
        return output.toString();
    }

    public static String html(String text, String color, String muted) {
        StringBuilder output = new StringBuilder("<html><body style='font-family:Segoe UI;font-size:12pt;color:"
                + color + "'>");
        String[] lines = text.split("\\R", -1);
        String fence = null;
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            Matcher delimiter = FENCE.matcher(line);
            if (delimiter.matches() && (fence == null || line.strip().startsWith(fence))) {
                output.append(fence == null ? "<pre>" : "</pre>");
                fence = fence == null ? delimiter.group(1) : null;
            } else if (fence != null) {
                output.append(escape(line)).append('\n');
            } else if (tableHeader(lines, i)) {
                output.append("<table border='1' cellspacing='0' cellpadding='6'>");
                row(output, line, "th");
                i++;
                while (i + 1 < lines.length && lines[i + 1].contains("|")) row(output, lines[++i], "td");
                output.append("</table>");
            } else if (HEADING.matcher(line).find()) {
                String tag = "h" + line.stripLeading().replaceFirst("[^#].*", "").length();
                output.append("<").append(tag).append(">").append(inline(HEADING.matcher(line).replaceFirst(""), true))
                        .append("</").append(tag).append(">");
            } else if (line.isBlank()) {
                output.append("<br>");
            } else if (line.matches("\\s*(---+|\\*\\*\\*+|___+)\\s*")) {
                output.append("<hr>");
            } else if (line.strip().startsWith(">")) {
                output.append("<blockquote style='color:").append(muted).append("'>")
                        .append(inline(line.strip().substring(1), true)).append("</blockquote>");
            } else {
                output.append(inline(line.replaceFirst("^\\s*[-*+]\\s+", "• "), true)).append("<br>");
            }
        }
        return output.append("</body></html>").toString();
    }

    private static void row(StringBuilder output, String line, String tag) {
        output.append("<tr>");
        for (String cell : cells(line)) {
            output.append("<").append(tag).append(">").append(inline(cell.strip(), true)).append("</").append(tag).append(">");
        }
        output.append("</tr>");
    }
}
