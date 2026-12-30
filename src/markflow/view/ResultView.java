package markflow.view;

import java.awt.*;
import java.awt.event.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.text.*;
import markflow.controller.AppController;
import markflow.model.Entry;
import markflow.model.Transcript;
import markflow.model.Settings.Format;
import markflow.service.TextTools;
import markflow.view.Icons.Glyph;
import static markflow.view.Style.*;

final class ResultView extends JPanel {
    private final Window owner;
    private final Style style;
    private final AppController controller;
    private Entry item;
    private String saved;
    private final String original;
    private final Transcript transcript;
    private final Runnable back;
    private final long originalTokens;
    private JCheckBox timestamps;
    private JComboBox<Transcript.Cue> segments;
    private final JTextArea editor = new JTextArea();
    private final JTextArea source = new JTextArea();
    private final JEditorPane rendered = new JEditorPane();
    private final JPanel pages = panel(new CardLayout());
    private final JButton edit, preview, raw, copy, save, fragment;
    private final JTextField search;
    private final JLabel message, file;
    private final JLabel[] values = new JLabel[7];
    private final Timer statsTimer = new Timer(280, e -> stats());
    private JTextComponent active;

    ResultView(Window owner, AppController controller, Style style, Entry item, String text, String original, Transcript transcript, Runnable back) {
        super(new BorderLayout(0, 18));
        setOpaque(false);
        this.owner = owner;
        this.controller = controller;
        this.style = style;
        this.item = item;
        this.saved = text;
        this.original = original;
        this.transcript = transcript;
        this.back = back;
        this.originalTokens = item.media() && original != null ? TextTools.stats(original).tokens() : 0;
        file = style.title(item.result().getFileName().toString());
        file.setToolTipText(item.result().toString());
        JButton returnButton = style.iconButton(Glyph.BACK, "Volver", back);
        JPanel header = horizontal(file, style.iconButton(Glyph.FOLDER, "Abrir carpeta", () -> controller.folder(this.item.result().getParent())));
        header.add(returnButton, BorderLayout.WEST);
        add(stack(header, gap(18), statistics()), BorderLayout.NORTH);

        editor.setText(text);
        source.setText(original);
        source.setEditable(false);
        rendered.setContentType("text/html");
        rendered.setEditable(false);
        for (JTextComponent area : List.of(editor, source, rendered)) {
            area.setFont(style.font.deriveFont(15f));
            area.setBackground(style.card);
            area.setForeground(style.ink);
            area.setSelectionColor(style.soft);
            area.setSelectedTextColor(style.ink);
            area.setCaretColor(style.ink);
            area.setBorder(padding(10, 10));
            area.setCaretPosition(0);
        }
        editor.setLineWrap(true);
        editor.setWrapStyleWord(true);
        source.setLineWrap(true);
        source.setWrapStyleWord(true);
        pages.add(style.scroll(editor), "editor");
        pages.add(style.scroll(rendered), "preview");
        pages.add(style.scroll(source), "original");
        edit = style.button(item.media() ? "Texto optimizado" : "Editor", null, false, () -> show("editor", editor));
        preview = style.button("Vista Markdown", null, false, () -> {
            rendered.setText(TextTools.html(editor.getText(), hex(style.ink), hex(style.muted)));
            rendered.setCaretPosition(0);
            show("preview", rendered);
        });
        raw = style.button("Original", null, false, () -> show("original", source));
        raw.setEnabled(original != null);
        search = style.field(12);
        search.setToolTipText(item.media() ? "Buscar en la transcripción" : "Buscar dentro del documento");
        search.addActionListener(e -> find());
        JButton find = style.iconButton(Glyph.SEARCH, "Buscar siguiente", this::find);
        JPanel tabs = item.media() ? row(edit, gap(6), raw) : row(edit, gap(6), preview, gap(6), raw);
        JPanel toolbar = horizontal(tabs, row(search, gap(5), find));
        if (item.media()) toolbar = stack(toolbar, gap(10), player());
        JPanel card = style.card(new BorderLayout(0, 12), 16);
        card.add(toolbar, BorderLayout.NORTH);
        card.add(pages);
        add(card);
        message = style.hint(" ");
        copy = style.button("Copiar todo", Glyph.COPY, false, () -> controller.copy(content()));
        copy.setToolTipText("Copiar para ChatGPT, Claude, Gemini o Codex");
        fragment = style.button("Fragmentos", Glyph.SPARK, false, this::fragments);
        fragment.setVisible(item.limit() > 0);
        save = style.button("Guardar como", Glyph.SAVE, true, this::save);
        add(horizontal(message, row(fragment, gap(7), copy, gap(7), save)), BorderLayout.SOUTH);
        statsTimer.setRepeats(false);
        editor.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { statsTimer.restart(); }
            public void removeUpdate(DocumentEvent e) { statsTimer.restart(); }
            public void changedUpdate(DocumentEvent e) { statsTimer.restart(); }
        });
        registerKeyboardAction(e -> search.requestFocusInWindow(), KeyStroke.getKeyStroke("ctrl F"), WHEN_IN_FOCUSED_WINDOW);
        registerKeyboardAction(e -> save(), KeyStroke.getKeyStroke("ctrl S"), WHEN_IN_FOCUSED_WINDOW);
        show("editor", editor);
    }

    Entry item() { return item; }

    ResultView rebuild(Style next) {
        ResultView rebuilt = new ResultView(owner, controller, next, item, saved, original, transcript, back);
        rebuilt.editor.setText(editor.getText());
        rebuilt.search.setText(search.getText());
        if (active == source) rebuilt.raw.doClick(0);
        if (active == rendered) rebuilt.preview.doClick(0);
        if (item.media()) {
            rebuilt.timestamps.setSelected(timestamps.isSelected());
            rebuilt.segments.setSelectedIndex(segments.getSelectedIndex());
        }
        return rebuilt;
    }

    private JPanel player() {
        timestamps = style.check("Marcas de tiempo", transcript.hasTimestamps(editor.getText()));
        timestamps.addActionListener(e -> {
            try {
                editor.setText(transcript.timestamps(editor.getText(), timestamps.isSelected()));
                editor.setCaretPosition(0);
            } catch (java.io.IOException ex) {
                timestamps.setSelected(!timestamps.isSelected());
                owner.error(ex.getMessage());
            }
        });
        segments = style.combo(transcript.cues().toArray(Transcript.Cue[]::new));
        segments.setPreferredSize(new Dimension(240, 36));
        segments.setToolTipText("Selecciona el segmento desde el que quieres escuchar");
        JButton play = style.iconButton(Glyph.PLAY, "Reproducir desde la marca", () -> {
            Transcript.Cue cue = (Transcript.Cue) segments.getSelectedItem();
            controller.play(item, cue.seconds());
            notice("Reproduciendo desde " + cue.start());
        });
        JButton stop = style.iconButton(Glyph.STOP, "Detener reproducción", () -> {
            controller.stopPlayback();
            notice("Reproducción detenida.");
        });
        boolean available = controller.catalog().player() && java.nio.file.Files.isRegularFile(item.input());
        play.setEnabled(available);
        stop.setEnabled(available);
        if (!available) play.setToolTipText("Se necesita FFplay y el archivo original para reproducir");
        return horizontal(segments, row(play, gap(5), stop, gap(16), timestamps));
    }

    private String hex(Color color) { return String.format("#%06x", color.getRGB() & 0xffffff); }

    private JPanel statistics() {
        JPanel stats = style.card(new GridLayout(1, 7, 6, 0), 15);
        String[] keys = item.media()
                ? new String[]{"Duración", "Tokens antes", "Palabras", "Caracteres", "Tokens ahora", "Diferencia", "Tiempo"}
                : new String[]{"Original", "Resultado", "Palabras", "Caracteres", "Tokens est.", "Reducción", "Tiempo"};
        for (int i = 0; i < keys.length; i++) {
            values[i] = style.heading("");
            JLabel key = style.hint(keys[i]);
            if (i == 4) key.setToolTipText("Estimación por grupos de hasta cuatro letras o dígitos y signos individuales.");
            if (i == 5 && !item.media()) key.setToolTipText("Variación del tamaño en bytes respecto al archivo original.");
            stats.add(stack(key, gap(5), values[i]));
        }
        return stats;
    }

    private String size(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1048576) return String.format("%.1f KB", bytes / 1024.0);
        return String.format("%.1f MB", bytes / 1048576.0);
    }

    private void stats() {
        String text = content();
        long bytes = text.getBytes(StandardCharsets.UTF_8).length;
        TextTools.Stats stats = TextTools.stats(text);
        values[0].setText(item.media() ? item.length() : size(item.bytes()));
        values[1].setText(item.media() ? String.format("≈ %,d", originalTokens) : size(bytes));
        values[2].setText(String.format("%,d", stats.words()));
        values[3].setText(String.format("%,d", stats.characters()));
        values[4].setText(String.format("≈ %,d", stats.tokens()));
        if (item.media()) values[5].setText(String.format("%+,d", stats.tokens() - originalTokens));
        else values[5].setText(item.bytes() == 0 ? "—" : String.format("%.1f %%", 100.0 * (1 - bytes / (double) item.bytes())));
        values[6].setText(String.format("%.2f s", item.millis() / 1000.0));
    }

    private String content() { return active == source ? original : editor.getText(); }
    boolean dirty() { return !editor.getText().equals(saved); }

    private void show(String page, JTextComponent area) {
        active = area;
        ((CardLayout) pages.getLayout()).show(pages, page);
        edit.setSelected(area == editor);
        raw.setSelected(area == source);
        preview.setSelected(area == rendered);
        if (timestamps != null) timestamps.setEnabled(area == editor);
        message.setText(area == source ? "Texto original" : " ");
        stats();
    }

    private void find() {
        String query = search.getText();
        if (query.isBlank()) return;
        try {
            String text = active.getDocument().getText(0, active.getDocument().getLength());
            int match = locate(text, query, active.getSelectionEnd());
            if (match == -1) match = locate(text, query, 0);
            if (match == -1) {
                notice("Sin coincidencias.");
                return;
            }
            active.requestFocusInWindow();
            active.select(match, match + query.length());
            notice("Coincidencia encontrada.");
        } catch (BadLocationException ex) {
            notice("Vuelve a intentar la búsqueda.");
        }
    }

    private int locate(String text, String query, int start) {
        for (int i = start; i <= text.length() - query.length(); i++)
            if (text.regionMatches(true, i, query, 0, query.length())) return i;
        return -1;
    }

    private void save() {
        if (controller.busy()) return;
        JComboBox<Format> format = style.combo(item.media() ? Format.values() : Format.textFormats());
        format.setSelectedItem(active == source && !item.media() ? Format.MARKDOWN : item.format());
        int action = JOptionPane.showOptionDialog(owner, format, "Formato de la copia", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE, null, new String[]{"Elegir carpeta", "Cancelar"}, "Elegir carpeta");
        if (action != 0) return;
        Path folder = owner.pickFolder(item.result().getParent());
        if (folder != null) {
            Format selected = (Format) format.getSelectedItem();
            String data = active == source && selected.subtitles() ? transcript.text(false, false) : content();
            controller.saveAs(item, folder, selected, data);
        }
    }

    void saved(Entry entry) {
        item = entry;
        file.setText(item.result().getFileName().toString());
        file.setToolTipText(item.result().toString());
        if (active != source) saved = editor.getText();
        notice("Guardado en " + item.result().getFileName());
    }

    void notice(String text) { message.setText(text); }

    void enabled(boolean ready) {
        save.setEnabled(ready);
        editor.setEditable(ready);
        for (JButton b : List.of(preview, edit, copy, fragment)) b.setEnabled(ready);
        raw.setEnabled(ready && original != null);
        if (timestamps != null) timestamps.setEnabled(ready && active == editor);
    }

    private void fragments() {
        List<String> parts = TextTools.chunks(content(), item.limit());
        JDialog dialog = new JDialog(owner, "Fragmentos", true);
        JTextArea part = new JTextArea(15, 52);
        part.setEditable(false);
        part.setLineWrap(true);
        part.setWrapStyleWord(true);
        part.setBorder(padding(10, 10));
        JLabel number = style.heading("");
        JSpinner index = new JSpinner(new SpinnerNumberModel(1, 1, parts.size(), 1));
        Runnable update = () -> {
            int current = (int) index.getValue();
            part.setText(parts.get(current - 1));
            part.setCaretPosition(0);
            number.setText("Fragmento " + current + " de " + parts.size() + "  ·  ≈ " + TextTools.stats(part.getText()).tokens() + " tokens");
        };
        index.addChangeListener(e -> update.run());
        update.run();
        JLabel status = style.hint(" ");
        JButton copyPart = style.button("Copiar fragmento", Glyph.COPY, true, () -> {
            controller.copy(part.getText());
            status.setText("Copiado");
        });
        JPanel content = new JPanel(new BorderLayout(0, 16));
        content.setBorder(padding(20, 22));
        content.add(horizontal(number, index), BorderLayout.NORTH);
        content.add(style.scroll(part));
        content.add(horizontal(status, copyPart), BorderLayout.SOUTH);
        dialog.setContentPane(content);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }
}
