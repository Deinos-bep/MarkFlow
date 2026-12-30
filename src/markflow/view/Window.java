package markflow.view;

import java.awt.*;
import java.awt.datatransfer.DataFlavor;
import java.awt.event.*;
import java.io.*;
import java.nio.file.*;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.*;
import markflow.controller.AppController;
import markflow.model.*;
import markflow.model.Entry.State;
import markflow.model.Settings.*;
import markflow.view.Icons.Glyph;
import static markflow.view.Style.*;

public final class Window extends JFrame {
    private enum Page { CONVERT, MEDIA, HISTORY, SETTINGS, RESULT }
    private final AppController controller;
    private Style style, coral;
    private MediaPanel media;
    private JButton mediaNav;
    private Page lastModule = Page.CONVERT;
    private JComboBox<String> filters;
    private JTextField whisper, models, ffmpeg;
    private JLabel tools;
    private Page page = Page.CONVERT;
    private Page previous;
    private JPanel body;
    private JButton convertNav, historyNav, settingsNav, theme, convert, cancel, select, remove, clear, open, optimize;
    private JButton clearHistory, openHistory, chooseFolder, folderButton, verify, saveSettings;
    private JLabel status, count, version, destination, feedback;
    private JComboBox<Format> formats, defaultFormat;
    private JComboBox<Theme> themes;
    private JTextField executable, defaultFolder;
    private FileTable queue, history;
    private JProgressBar progress;
    private ResultView result;
    private final Timer feedbackTimer = new Timer(4500, e -> feedback.setText(" "));
    private final TransferHandler dropHandler = new TransferHandler() {
        @Override public boolean canImport(TransferSupport support) {
            return !controller.busy() && (page == Page.CONVERT || page == Page.MEDIA) && support.isDataFlavorSupported(DataFlavor.javaFileListFlavor);
        }

        @Override public boolean importData(TransferSupport support) {
            if (!canImport(support)) return false;
            try {
                var files = (List<?>) support.getTransferable().getTransferData(DataFlavor.javaFileListFlavor);
                controller.add(files.stream().map(File.class::cast).map(File::toPath).toList());
                return true;
            } catch (Exception ex) {
                notice("No se pudieron añadir los archivos. Inténtalo con Seleccionar archivos.");
                return false;
            }
        }
    };

    public Window(AppController controller) {
        super("MarkFlow");
        this.controller = controller;
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(1000, 690));
        setSize(1160, 790);
        setLocationRelativeTo(null);
        setIconImages(List.of(Icons.logo(16), Icons.logo(32), Icons.logo(64), Icons.logo(128)));
        feedbackTimer.setRepeats(false);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {
                if (leaveResult()) controller.close();
            }
        });
        setTransferHandler(dropHandler);
    }

    public void display() {
        rebuild();
        setVisible(true);
    }

    private boolean dark() {
        Theme selected = controller.settings().theme();
        if (selected != Theme.SYSTEM) return selected == Theme.DARK;
        try {
            Process command = new ProcessBuilder("reg.exe", "query",
                    "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize",
                    "/v", "AppsUseLightTheme").redirectErrorStream(true).start();
            try (InputStream input = command.getInputStream()) {
                return new String(input.readAllBytes()).strip().endsWith("0x0");
            }
        } catch (IOException ex) {
            return false;
        }
    }

    public void rebuild() {
        String prompt = media == null ? "" : media.prompt();
        style = new Style(dark());
        coral = new Style(style.dark, true);
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(style.bg);
        root.add(sidebar(), BorderLayout.WEST);
        body = panel(new CardLayout());
        body.setBorder(padding(26, 32));
        body.add(conversionPage(), Page.CONVERT.name());
        media = new MediaPanel(this, controller, coral);
        media.prompt(prompt);
        body.add(media, Page.MEDIA.name());
        body.add(historyPage(), Page.HISTORY.name());
        body.add(settingsPage(), Page.SETTINGS.name());
        root.add(body);
        if (result != null) {
            result = result.rebuild(result.item().media() ? coral : style);
            body.add(result, Page.RESULT.name());
        }
        setContentPane(root);
        showPage(page);
        revalidate();
        repaint();
    }

    private JButton navigation(String text, Glyph icon, Page target) {
        Style palette = target == Page.MEDIA ? coral : style;
        JButton button = palette.button(text, icon, false, () -> navigate(target));
        if (target == Page.MEDIA || target == Page.CONVERT)
            button.setIcon(Icons.icon(icon, 18, palette.accent));
        button.setName("Ir a " + text);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setMaximumSize(new Dimension(200, 46));
        button.putClientProperty("flat", true);
        return button;
    }

    private JPanel sidebar() {
        JPanel side = new JPanel(new BorderLayout());
        side.setBackground(style.card);
        side.setPreferredSize(new Dimension(202, 0));
        side.setBorder(padding(28, 15));
        JLabel brand = style.label("MarkFlow", 21, true, style.ink);
        brand.setIcon(new ImageIcon(Icons.logo(36)));
        brand.setIconTextGap(10);
        brand.setBorder(padding(0, 8));
        convertNav = navigation("Documentos", Glyph.DOCUMENT, Page.CONVERT);
        mediaNav = navigation("Audio y video", Glyph.WAVE, Page.MEDIA);
        historyNav = navigation("Historial", Glyph.HISTORY, Page.HISTORY);
        settingsNav = navigation("Configuración", Glyph.SETTINGS, Page.SETTINGS);
        side.add(stack(brand, gap(34), convertNav, gap(6), mediaNav, gap(6), historyNav, gap(6), settingsNav), BorderLayout.NORTH);
        JLabel local = style.hint("Procesamiento local");
        local.setIcon(Icons.icon(Glyph.SHIELD, 17, style.success));
        local.setIconTextGap(7);
        local.setBorder(padding(0, 7));
        theme = style.button(style.dark ? "Modo claro" : "Modo oscuro", style.dark ? Glyph.SUN : Glyph.MOON, false, () -> {
            Settings s = controller.settings();
            controller.update(new Settings(s.executable(), s.folder(), s.format(),
                    style.dark ? Theme.LIGHT : Theme.DARK, s.options(), s.media()));
        });
        theme.putClientProperty("flat", true);
        theme.setHorizontalAlignment(SwingConstants.LEFT);
        side.add(stack(theme, gap(16), local), BorderLayout.SOUTH);
        return side;
    }

    private boolean leaveResult() {
        return page != Page.RESULT || !result.dirty() || confirm("¿Descartar los cambios sin guardar?");
    }

    private void navigate(Page target) {
        if (page == target || controller.busy() || !leaveResult()) return;
        if (page == Page.RESULT) {
            controller.stopPlayback();
            body.remove(result);
            result = null;
        }
        showPage(target);
    }

    private void showPage(Page target) {
        page = target;
        if (page == Page.CONVERT || page == Page.MEDIA) {
            lastModule = page;
            controller.selectModule(page == Page.MEDIA);
        }
        ((CardLayout) body.getLayout()).show(body, page.name());
        if (page == Page.SETTINGS) fillSettings();
        refresh();
    }

    private JPanel conversionPage() {
        JPanel content = panel(new BorderLayout(0, 18));
        feedback = style.hint(" ");
        feedback.setForeground(style.accent);
        JPanel header = horizontal(style.title("Convertir documentos"), feedback);
        select = style.button("Seleccionar archivos", Glyph.PLUS, false, this::pickFiles);
        JPanel drop = dropArea(style, select, "PDF, Word, Excel, PowerPoint, HTML y más", 144);
        content.add(stack(header, gap(20), drop, gap(18), outputPanel()), BorderLayout.NORTH);
        queue = new FileTable(false, style);
        queue.setTransferHandler(dropHandler);
        count = style.heading("Archivos");
        remove = style.iconButton(Glyph.CLOSE, "Quitar seleccionado", () -> controller.remove(queue.getSelectedRow()));
        clear = style.button("Vaciar lista", Glyph.DELETE, false, controller::clearQueue);
        open = style.button("Ver resultado", Glyph.OPEN, false, () -> openSelected(queue));
        JPanel list = style.card(new BorderLayout(0, 10), 16);
        list.add(horizontal(count, row(open, gap(8), remove, gap(8), clear)), BorderLayout.NORTH);
        JScrollPane table = style.scroll(queue);
        table.setTransferHandler(dropHandler);
        list.add(table);
        content.add(list);
        convert = style.button("Convertir", Glyph.ARROW, true, controller::convert);
        convert.setHorizontalTextPosition(SwingConstants.LEFT);
        convert.setBorder(padding(12, 25));
        cancel = style.button("Cancelar", Glyph.STOP, false, controller::cancel);
        status = style.hint("Selecciona archivos para empezar");
        progress = new JProgressBar();
        progress.setPreferredSize(new Dimension(240, 6));
        progress.setBorderPainted(false);
        progress.setBackground(style.border);
        progress.setForeground(style.primary);
        content.add(horizontal(stack(status, gap(9), progress), row(cancel, gap(10), convert)), BorderLayout.SOUTH);
        return content;
    }

    JPanel dropArea(Style style, JButton select, String formats, int height) {
        JPanel drop = new JPanel(new GridBagLayout()) {
            @Override protected void paintComponent(Graphics source) {
                Graphics2D g = (Graphics2D) source.create();
                Icons.smooth(g);
                g.setColor(style.card);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                g.setColor(style.media ? style.primary : style.dark ? style.accent : new Color(0xB7AEF3));
                g.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1, new float[]{5, 5}, 0));
                g.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 20, 20);
                g.dispose();
            }
        };
        drop.setOpaque(false);
        drop.setTransferHandler(dropHandler);
        drop.setPreferredSize(new Dimension(0, height));
        JLabel upload = new JLabel(Icons.icon(Glyph.UPLOAD, 28, style.accent)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D copy = (Graphics2D) g.create();
                Icons.smooth(copy);
                copy.setColor(style.soft);
                copy.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
                copy.dispose();
                super.paintComponent(g);
            }
        };
        upload.setPreferredSize(new Dimension(56, 56));
        JPanel caption = stack(style.heading("Arrastra tus archivos aquí"), gap(6),
                style.hint(formats));
        drop.add(row(upload, gap(18), caption, gap(40), select));
        return drop;
    }

    private JPanel outputPanel() {
        JPanel options = style.card(new BorderLayout(18, 0), 16);
        formats = style.combo(Format.textFormats());
        formats.addActionListener(e -> {
            Format format = (Format) formats.getSelectedItem();
            Settings s = controller.settings();
            if (format != s.format()) controller.update(s.output(s.folder(), format, s.options()));
        });
        destination = style.hint("");
        destination.setIcon(Icons.icon(Glyph.FOLDER, 18, style.accent));
        destination.setIconTextGap(8);
        chooseFolder = style.iconButton(Glyph.FOLDER, "Elegir carpeta de destino", () -> {
            Settings s = controller.settings();
            Path path = pickFolder(s.folder());
            if (path != null) controller.update(s.output(path, s.format(), s.options()));
        });
        folderButton = style.iconButton(Glyph.OPEN, "Abrir carpeta de destino", () -> controller.folder(controller.settings().folder()));
        optimize = style.button("Optimizar para IA", Glyph.SPARK, false, this::optionsDialog);
        options.add(stack(style.hint("Formato de salida"), gap(7), formats), BorderLayout.WEST);
        JPanel folder = horizontal(destination, row(chooseFolder, gap(6), folderButton));
        options.add(stack(style.hint("Carpeta de destino"), gap(7), folder));
        JPanel right = panel(new BorderLayout());
        right.add(optimize, BorderLayout.SOUTH);
        options.add(right, BorderLayout.EAST);
        return options;
    }

    private JPanel historyPage() {
        JPanel content = panel(new BorderLayout(0, 22));
        history = new FileTable(true, style);
        filters = style.combo(new String[]{"Todos", "Documentos", "Audio", "Video"});
        filters.addActionListener(e -> refreshHistory());
        clearHistory = style.button("Borrar historial", Glyph.DELETE, false, () -> {
            if (confirm("¿Borrar el historial y las copias internas del texto original? Los archivos exportados se conservarán."))
                controller.clearHistory();
        });
        openHistory = style.button("Ver resultado", Glyph.OPEN, true, () -> openSelected(history));
        content.add(horizontal(style.title("Historial"), row(filters, gap(10), clearHistory, gap(10), openHistory)), BorderLayout.NORTH);
        JPanel list = style.card(new BorderLayout(), 18);
        list.add(style.scroll(history));
        content.add(list);
        return content;
    }

    private void refreshHistory() {
        int filter = filters.getSelectedIndex();
        history.update(controller.history().stream().filter(e -> filter == 0 || e.kind().ordinal() == filter - 1).toList());
    }

    private JPanel settingsPage() {
        JPanel content = panel(new BorderLayout(0, 14));
        content.add(style.title("Configuración"), BorderLayout.NORTH);
        themes = style.combo(Theme.values());
        defaultFormat = style.combo(Format.textFormats());
        defaultFolder = style.field(30);
        executable = style.field(30);
        verify = style.button("Verificar", Glyph.CHECK, false, () -> {
            Path path = path(executable);
            if (path != null) controller.verify(path);
        });
        version = style.hint(" ");
        JButton browse = style.iconButton(Glyph.FOLDER, "Buscar markitdown.exe", () -> {
            JFileChooser chooser = chooser(controller.settings().executable().getParent());
            chooser.setFileFilter(new FileNameExtensionFilter("Ejecutables de Windows", "exe"));
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION)
                executable.setText(chooser.getSelectedFile().getAbsolutePath());
        });
        JButton browseFolder = style.iconButton(Glyph.FOLDER, "Buscar carpeta", () -> {
            Path selected = pickFolder(controller.settings().folder());
            if (selected != null) defaultFolder.setText(selected.toString());
        });
        whisper = style.field(24);
        models = style.field(24);
        ffmpeg = style.field(24);
        tools = style.hint(" ");
        JButton scan = style.button("Detectar", Glyph.SEARCH, false, () -> {
            MediaSettings defaults = MediaSettings.defaults();
            fillTools(defaults);
            showTools(markflow.service.MediaCatalog.scan(defaults));
        });
        JPanel panel = style.card(new BorderLayout(), 18);
        panel.add(stack(style.heading("MarkItDown"), gap(6),
                horizontal(executable, row(browse, gap(8), verify)), gap(5), version, gap(14),
                horizontal(style.heading("Audio y video"), scan), gap(6),
                toolRow("Whisper.cpp", whisper, false), gap(6), toolRow("Modelos", models, true), gap(6),
                toolRow("FFmpeg", ffmpeg, false), gap(6), tools, gap(14),
                style.heading("Preferencias"), gap(6), style.hint("Carpeta de salida predeterminada"), gap(5),
                horizontal(defaultFolder, browseFolder), gap(10),
                horizontal(stack(style.hint("Formato de documentos"), gap(5), defaultFormat),
                        stack(style.hint("Tema"), gap(5), themes))), BorderLayout.NORTH);
        JScrollPane scroll = style.scroll(panel);
        scroll.getViewport().setBackground(style.bg);
        content.add(scroll);
        saveSettings = style.button("Guardar cambios", Glyph.CHECK, true, () -> {
            Path exe = path(executable);
            Path destination = path(defaultFolder);
            Path cli = path(whisper);
            Path directory = path(models);
            Path converter = path(ffmpeg);
            if (exe != null && destination != null && cli != null && directory != null && converter != null) {
                MediaSettings paths = controller.settings().media().paths(cli, directory, converter);
                controller.update(new Settings(exe, destination, (Format) defaultFormat.getSelectedItem(),
                        (Theme) themes.getSelectedItem(), controller.settings().options(), paths));
                showPage(lastModule);
            }
        });
        content.add(horizontal(style.hint("Los ajustes se guardan en este equipo."), saveSettings), BorderLayout.SOUTH);
        return content;
    }

    private JPanel toolRow(String label, JTextField field, boolean folder) {
        JLabel heading = style.hint(label);
        heading.setPreferredSize(new Dimension(104, 34));
        JPanel row = horizontal(field, style.iconButton(Glyph.FOLDER, "Buscar " + label, () -> {
            Path current = path(field);
            if (current == null) return;
            if (folder) {
                Path selected = pickFolder(current);
                if (selected != null) field.setText(selected.toString());
            } else {
                JFileChooser chooser = chooser(current.getParent());
                chooser.setFileFilter(new FileNameExtensionFilter("Ejecutables de Windows", "exe"));
                if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION)
                    field.setText(chooser.getSelectedFile().getAbsolutePath());
            }
        }));
        row.add(heading, BorderLayout.WEST);
        return row;
    }

    private void fillTools(MediaSettings settings) {
        whisper.setText(settings.whisper().toString());
        models.setText(settings.models().toString());
        ffmpeg.setText(settings.ffmpeg().toString());
    }

    private void showTools(markflow.service.MediaCatalog catalog) {
        int number = catalog.models().size();
        String summary = "Whisper " + (catalog.whisper() ? "disponible" : "ausente")
                + " · " + number + (number == 1 ? " modelo" : " modelos")
                + " · FFmpeg " + (catalog.ffmpeg() ? "listo" : "ausente")
                + " · FFprobe " + (catalog.probe() ? "listo" : "ausente")
                + " · FFplay " + (catalog.player() ? "listo" : "opcional");
        tools.setText(summary);
        tools.setToolTipText(catalog.missing().isEmpty() ? summary : catalog.missing());
        tools.setForeground(catalog.missing().isEmpty() ? style.success : style.error);
    }

    private void fillSettings() {
        Settings s = controller.settings();
        executable.setText(s.executable().toString());
        defaultFolder.setText(s.folder().toString());
        defaultFormat.setSelectedItem(s.format());
        themes.setSelectedItem(s.theme());
        fillTools(s.media());
        controller.refreshCatalog();
        showTools(controller.catalog());
    }

    private Path path(JTextField field) {
        try {
            Path path = Path.of(field.getText().strip());
            if (path.isAbsolute() && path.getParent() != null) return path;
            if (path.isAbsolute() && (field == defaultFolder || field == models)) return path;
        } catch (InvalidPathException ex) {
            // Mostrar el mismo aviso para rutas incompletas y caracteres no válidos.
        }
        error("Indica una ruta completa de Windows.");
        return null;
    }

    void optionsDialog() {
        Settings s = controller.settings();
        Options o = s.options();
        JCheckBox spaces = style.check("Eliminar espacios innecesarios", o.spaces());
        JCheckBox blanks = style.check("Eliminar líneas vacías repetidas", o.blanks());
        JCheckBox characters = style.check("Limpiar caracteres invisibles y de control", o.characters());
        JCheckBox titles = style.check("Conservar títulos y subtítulos", o.titles());
        JCheckBox tables = style.check("Conservar tablas", o.tables());
        JCheckBox code = style.check("Conservar bloques de código", o.code());
        JCheckBox split = style.check("Dividir para copiar por fragmentos", o.split());
        JSpinner limit = new JSpinner(new SpinnerNumberModel(o.limit(), 1, 1000000, 100));
        limit.setEnabled(o.split());
        split.addActionListener(e -> limit.setEnabled(split.isSelected()));
        JDialog dialog = new JDialog(this, "Optimizar para IA", true);
        JButton apply = style.button("Aplicar", Glyph.CHECK, true, () -> {
            try {
                limit.commitEdit();
            } catch (java.text.ParseException e) {
                error("El límite debe estar entre 1 y 1 000 000.");
                return;
            }
            controller.update(s.output(s.folder(), s.format(), new Options(spaces.isSelected(), blanks.isSelected(),
                    characters.isSelected(), titles.isSelected(), tables.isSelected(), code.isSelected(),
                    split.isSelected(), (Integer) limit.getValue())));
            dialog.dispose();
        });
        JPanel content = stack(style.heading("Limpieza"), gap(6), spaces, blanks, characters, gap(18),
                style.heading("Estructura Markdown"), gap(6), titles, tables, code, gap(18),
                style.heading("Fragmentos"), gap(6), split, gap(6), horizontal(style.hint("Tokens estimados por fragmento"), limit),
                gap(22), horizontal(style.hint("El original estará disponible en el editor."), apply));
        content.setBorder(padding(24, 26));
        dialog.setContentPane(content);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private JFileChooser chooser(Path path) {
        JFileChooser chooser = new JFileChooser(path.toFile());
        chooser.setLocale(java.util.Locale.forLanguageTag("es-ES"));
        chooser.updateUI();
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.setFileFilter(new javax.swing.filechooser.FileFilter() {
            public boolean accept(File file) { return true; }
            public String getDescription() { return "Todos los archivos"; }
        });
        chooser.setApproveButtonText("Seleccionar");
        chooser.setDialogTitle("Seleccionar archivos");
        return chooser;
    }

    void pickFiles() {
        JFileChooser chooser = chooser(Path.of(System.getProperty("user.home")));
        chooser.setMultiSelectionEnabled(true);
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION)
            controller.add(java.util.Arrays.stream(chooser.getSelectedFiles()).map(File::toPath).toList());
    }

    Path pickFolder(Path initial) {
        JFileChooser chooser = chooser(initial);
        chooser.setDialogTitle("Seleccionar carpeta de destino");
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) return chooser.getSelectedFile().toPath();
        return null;
    }

    void openSelected(FileTable table) {
        int index = table.getSelectedRow();
        if (index != -1) controller.open(table.items.get(index));
    }

    public void result(Entry item, String text, String original, Transcript transcript) {
        previous = page;
        result = new ResultView(this, controller, item.media() ? coral : style, item, text, original, transcript, () -> navigate(previous));
        body.add(result, Page.RESULT.name());
        showPage(Page.RESULT);
    }

    public void saved(Entry entry) {
        result.saved(entry);
    }

    public void refresh() {
        boolean ready = !controller.busy();
        Settings s = controller.settings();
        if (controller.media()) media.refresh();
        else queue.update(controller.queue());
        refreshHistory();
        count.setText("Archivos  ·  " + queue.items.size());
        if (queue.items.isEmpty()) {
            status.setText("Selecciona archivos para empezar");
            progress.setValue(0);
        } else if (queue.items.stream().allMatch(item -> item.state() == State.QUEUED)) {
            status.setText("Listo para convertir");
            progress.setValue(0);
        }
        formats.setSelectedItem(s.format());
        destination.setText(s.folder().toString());
        destination.setToolTipText(destination.getText());
        folderButton.setEnabled(ready);
        version.setText(controller.version());
        version.setForeground(controller.version().endsWith("Disponible") ? style.success : style.muted);
        convertNav.setSelected(page == Page.CONVERT || page == Page.RESULT && previous == Page.CONVERT);
        mediaNav.setSelected(page == Page.MEDIA || page == Page.RESULT && previous == Page.MEDIA);
        historyNav.setSelected(page == Page.HISTORY || page == Page.RESULT && previous == Page.HISTORY);
        settingsNav.setSelected(page == Page.SETTINGS);
        for (JComponent c : new JComponent[]{convertNav, mediaNav, historyNav, settingsNav, theme, select, formats,
                chooseFolder, optimize, verify, saveSettings}) c.setEnabled(ready);
        clear.setEnabled(ready && !queue.items.isEmpty());
        clearHistory.setEnabled(ready && !controller.history().isEmpty());
        convert.setEnabled(ready && !queue.items.isEmpty());
        cancel.setVisible(controller.converting());
        updateSelection();
        if (result != null) result.enabled(ready);
    }

    private void updateSelection() {
        if (media != null) media.selection();
        remove.setEnabled(!controller.busy() && queue.getSelectedRow() != -1);
        updateOpen(queue, open);
        updateOpen(history, openHistory);
    }

    void updateOpen(FileTable table, JButton button) {
        int row = table.getSelectedRow();
        Entry item = row < 0 || row >= table.items.size() ? null : table.items.get(row);
        boolean detail = item != null && !item.message().isEmpty();
        button.setText(detail ? "Ver detalle" : "Ver resultado");
        button.setEnabled(!controller.busy() && item != null && (detail || item.state() == State.DONE));
    }

    public void progress(int value, int maximum, String text) {
        if (controller.media()) {
            media.progress(value, maximum, text);
            return;
        }
        progress.setMaximum(maximum);
        progress.setValue(value);
        status.setText(text.isBlank() ? value + " de " + maximum + " procesados" : text);
        status.setToolTipText(status.getText());
    }

    public void mediaProgress(int index, int total, int percent, String phase) {
        if (controller.converting()) media.phase(index, total, percent, phase);
    }

    public void notice(String text) {
        if (page == Page.RESULT) result.notice(text);
        else if (page == Page.MEDIA) media.notice(text);
        else {
            feedback.setText(text);
            feedbackTimer.restart();
        }
    }

    public void error(String message) {
        JOptionPane.showMessageDialog(this, message, "MarkFlow", JOptionPane.WARNING_MESSAGE);
    }

    private boolean confirm(String message) {
        return JOptionPane.showOptionDialog(this, message, "MarkFlow", JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE, null, new String[]{"Aceptar", "Cancelar"}, "Cancelar") == 0;
    }

    final class FileTable extends JTable {
        List<Entry> items = List.of();
        private final boolean records;
        private final String[] headings;

        FileTable(boolean records, Style style) {
            this.records = records;
            headings = records ? new String[]{"Archivo", "Tipo", "Fecha", "Formato", "Estado"}
                    : style.media ? new String[]{"Archivo", "Tipo", "Duración", "Estado"}
                    : new String[]{"Archivo", "Tipo", "Estado"};
            setModel(new AbstractTableModel() {
                public int getRowCount() { return items.size(); }
                public int getColumnCount() { return headings.length; }
                public String getColumnName(int column) { return headings[column]; }
                public Object getValueAt(int row, int col) {
                    Entry item = items.get(row);
                    String name = item.input().getFileName().toString();
                    if (col == 0) return name;
                    if (col == headings.length - 1) return item.state();
                    if (records) {
                        if (col == 1) return switch (item.kind()) {
                            case AUDIO -> "Audio";
                            case VIDEO -> "Video";
                            case DOCUMENT -> "Documento";
                        };
                        return col == 2 ? item.time().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                                : item.format().extension;
                    }
                    if (col == 2) return item.length();
                    int dot = name.lastIndexOf('.');
                    return dot < 0 ? "—" : name.substring(dot + 1).toUpperCase(java.util.Locale.ROOT);
                }
            });
            setShowGrid(false);
            setRowHeight(42);
            setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            setSelectionBackground(style.soft);
            setSelectionForeground(style.ink);
            setFillsViewportHeight(true);
            setIntercellSpacing(new Dimension(0, 0));
            getTableHeader().setReorderingAllowed(false);
            getTableHeader().setPreferredSize(new Dimension(0, 32));
            getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
                @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                        boolean focus, int row, int column) {
                    super.getTableCellRendererComponent(table, value, selected, focus, row, column);
                    setFont(style.font.deriveFont(Font.BOLD, 12f));
                    setForeground(style.muted);
                    setBackground(style.card);
                    setBorder(padding(0, 10));
                    return this;
                }
            });
            getColumnModel().getColumn(0).setPreferredWidth(360);
            getColumnModel().getColumn(headings.length - 1).setPreferredWidth(130);
            if (records) {
                getColumnModel().getColumn(1).setPreferredWidth(100);
                getColumnModel().getColumn(2).setPreferredWidth(160);
            }
            setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
                @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                        boolean focus, int row, int column) {
                    super.getTableCellRendererComponent(table, value, selected, focus, row, column);
                    Entry entry = items.get(row);
                    setBorder(padding(0, 10));
                    Style palette = entry.media() ? coral : style;
                    Glyph glyph = switch (entry.kind()) {
                        case DOCUMENT -> Glyph.DOCUMENT;
                        case AUDIO -> Glyph.WAVE;
                        case VIDEO -> Glyph.VIDEO;
                    };
                    setIcon(column == 0 ? Icons.icon(glyph, 18, palette.accent) : null);
                    setBackground(selected ? palette.soft : palette.card);
                    setIconTextGap(9);
                    setForeground(value == State.DONE ? style.success : value == State.ERROR ? style.error
                            : value == State.RUNNING || records && column == 1 ? palette.accent : column == 0 ? style.ink : style.muted);
                    setToolTipText(entry.message().isEmpty() ? entry.input().toString() : entry.message());
                    return this;
                }
            });
            getSelectionModel().addListSelectionListener(e -> updateSelection());
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) {
                    if (e.getClickCount() == 2 && rowAtPoint(e.getPoint()) >= 0) openSelected(FileTable.this);
                }
            });
        }

        void update(List<Entry> next) {
            if (items.equals(next)) return;
            int selected = getSelectedRow();
            items = next;
            ((AbstractTableModel) getModel()).fireTableDataChanged();
            if (!items.isEmpty()) {
                int index = Math.min(Math.max(0, selected), items.size() - 1);
                setRowSelectionInterval(index, index);
            }
        }

        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (items.isEmpty()) {
                String text = records ? "Todavía no hay conversiones" : "La lista está vacía";
                graphics.setFont(style.font);
                graphics.setColor(style.muted);
                graphics.drawString(text, (getWidth() - graphics.getFontMetrics().stringWidth(text)) / 2, getHeight() / 2);
            }
        }
    }
}
