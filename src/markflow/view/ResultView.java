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

    ResultView(Window owner, AppController controller, Style style, Entry item, String text, String original, Runnable back) {
        super(new BorderLayout(0, 18));
        setOpaque(false);
        this.owner = owner;
        this.controller = controller;
        this.style = style;
        this.item = item;
        this.saved = text;
        this.original = original;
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
        edit = style.button("Editor", null, false, () -> show("editor", editor));
        preview = style.button("Vista Markdown", null, false, () -> {
            rendered.setText(TextTools.html(editor.getText(), hex(style.ink), hex(style.muted)));
            rendered.setCaretPosition(0);
            show("preview", rendered);
        });
        raw = style.button("Original", null, false, () -> show("original", source));
        raw.setEnabled(original != null);
        search = style.field(12);
        search.setToolTipText("Buscar dentro del documento");
        search.addActionListener(e -> find());
        JButton find = style.iconButton(Glyph.SEARCH, "Buscar siguiente", this::find);
        JPanel toolbar = horizontal(row(edit, gap(6), preview, gap(6), raw), row(search, gap(5), find));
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

    private String hex(Color color) { return String.format("#%06x", color.getRGB() & 0xffffff); }

    private JPanel statistics() {
        JPanel stats = style.card(new GridLayout(1, 7, 6, 0), 15);
        String[] keys = {"Original", "Resultado", "Palabras", "Caracteres", "Tokens est.", "Reducción", "Tiempo"};
        for (int i = 0; i < keys.length; i++) {
            values[i] = style.heading("");
            JLabel key = style.hint(keys[i]);
            if (i == 4) key.setToolTipText("Estimación por grupos de hasta cuatro letras o dígitos y signos individuales.");
            if (i == 5) key.setToolTipText("Variación del tamaño en bytes respecto al archivo original.");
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
        values[0].setText(size(item.bytes()));
        values[1].setText(size(bytes));
        values[2].setText(String.format("%,d", stats.words()));
        values[3].setText(String.format("%,d", stats.characters()));
        values[4].setText(String.format("≈ %,d", stats.tokens()));
        values[5].setText(item.bytes() == 0 ? "—" : String.format("%.1f %%", 100.0 * (1 - bytes / (double) item.bytes())));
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
        message.setText(area == source ? "Texto extraído original" : " ");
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
        JComboBox<Format> format = style.combo(Format.values());
        format.setSelectedItem(active == source ? Format.MARKDOWN : item.format());
        int action = JOptionPane.showOptionDialog(owner, format, "Formato de la copia", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE, null, new String[]{"Elegir carpeta", "Cancelar"}, "Elegir carpeta");
        if (action != 0) return;
        Path folder = owner.pickFolder(item.result().getParent());
        if (folder != null) controller.saveAs(item, folder, (Format) format.getSelectedItem(), content());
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
