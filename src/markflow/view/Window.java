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
    private enum Page { CONVERT, HISTORY, SETTINGS, RESULT }
    private final AppController controller;
    private Style style;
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
            return !controller.busy() && page == Page.CONVERT && support.isDataFlavorSupported(DataFlavor.javaFileListFlavor);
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
        style = new Style(dark());
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(style.bg);
        root.add(sidebar(), BorderLayout.WEST);
        body = panel(new CardLayout());
        body.setBorder(padding(26, 32));
        body.add(conversionPage(), Page.CONVERT.name());
        body.add(historyPage(), Page.HISTORY.name());
        body.add(settingsPage(), Page.SETTINGS.name());
        root.add(body);
        setContentPane(root);
        showPage(page);
        revalidate();
        repaint();
    }

    private JButton navigation(String text, Glyph icon, Page target) {
        JButton button = style.button(text, icon, false, () -> navigate(target));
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
        convertNav = navigation("Convertir", Glyph.CONVERT, Page.CONVERT);
        historyNav = navigation("Historial", Glyph.HISTORY, Page.HISTORY);
        settingsNav = navigation("Configuración", Glyph.SETTINGS, Page.SETTINGS);
        side.add(stack(brand, gap(34), convertNav, gap(6), historyNav, gap(6), settingsNav), BorderLayout.NORTH);
        JLabel local = style.hint("Procesamiento local");
        local.setIcon(Icons.icon(Glyph.SHIELD, 17, style.success));
        local.setIconTextGap(7);
        local.setBorder(padding(0, 7));
        theme = style.button(style.dark ? "Modo claro" : "Modo oscuro", style.dark ? Glyph.SUN : Glyph.MOON, false, () -> {
            Settings s = controller.settings();
            controller.update(new Settings(s.executable(), s.folder(), s.format(),
                    style.dark ? Theme.LIGHT : Theme.DARK, s.options()));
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
            body.remove(result);
            result = null;
        }
        showPage(target);
    }

    private void showPage(Page target) {
        page = target;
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
        JPanel drop = new JPanel(new GridBagLayout()) {
            @Override protected void paintComponent(Graphics source) {
                Graphics2D g = (Graphics2D) source.create();
                Icons.smooth(g);
                g.setColor(style.card);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                g.setColor(style.dark ? style.accent : new Color(0xB7AEF3));
                g.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1, new float[]{5, 5}, 0));
                g.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 20, 20);
                g.dispose();
            }
        };
        drop.setOpaque(false);
        drop.setTransferHandler(dropHandler);
        drop.setPreferredSize(new Dimension(0, 144));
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
                style.hint("PDF, Word, Excel, PowerPoint, HTML y más"));
        drop.add(row(upload, gap(18), caption, gap(40), select));
        content.add(stack(header, gap(20), drop, gap(18), outputPanel()), BorderLayout.NORTH);
        queue = new FileTable(false);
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

    private JPanel outputPanel() {
        JPanel options = style.card(new BorderLayout(18, 0), 16);
        formats = style.combo(Format.values());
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
        history = new FileTable(true);
        clearHistory = style.button("Borrar historial", Glyph.DELETE, false, () -> {
            if (confirm("¿Borrar el historial y las copias internas del texto original? Los archivos exportados se conservarán."))
                controller.clearHistory();
        });
        openHistory = style.button("Ver resultado", Glyph.OPEN, true, () -> openSelected(history));
        content.add(horizontal(style.title("Historial"), row(clearHistory, gap(10), openHistory)), BorderLayout.NORTH);
        JPanel list = style.card(new BorderLayout(), 18);
        list.add(style.scroll(history));
        content.add(list);
        return content;
    }

    private JPanel settingsPage() {
        JPanel content = panel(new BorderLayout(0, 22));
        content.add(style.title("Configuración"), BorderLayout.NORTH);
        themes = style.combo(Theme.values());
        defaultFormat = style.combo(Format.values());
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
        JPanel panel = style.card(new BorderLayout(), 24);
        panel.add(stack(style.heading("MarkItDown"), gap(12), style.hint("Ruta del ejecutable"), gap(6),
                horizontal(executable, row(browse, gap(8), verify)), gap(10), version, gap(28),
                style.heading("Preferencias"), gap(12), style.hint("Carpeta de salida predeterminada"), gap(6),
                horizontal(defaultFolder, browseFolder), gap(18),
                horizontal(stack(style.hint("Formato de salida"), gap(6), defaultFormat),
                        stack(style.hint("Tema"), gap(6), themes))), BorderLayout.NORTH);
        content.add(panel);
        saveSettings = style.button("Guardar cambios", Glyph.CHECK, true, () -> {
            Path exe = path(executable);
            Path destination = path(defaultFolder);
            if (exe != null && destination != null) {
                controller.update(new Settings(exe, destination, (Format) defaultFormat.getSelectedItem(),
                        (Theme) themes.getSelectedItem(), controller.settings().options()));
                navigate(Page.CONVERT);
            }
        });
        content.add(horizontal(style.hint("Los ajustes se guardan en este equipo."), saveSettings), BorderLayout.SOUTH);
        return content;
    }

    private void fillSettings() {
        Settings s = controller.settings();
        executable.setText(s.executable().toString());
        defaultFolder.setText(s.folder().toString());
        defaultFormat.setSelectedItem(s.format());
        themes.setSelectedItem(s.theme());
    }

    private Path path(JTextField field) {
        try {
            Path path = Path.of(field.getText().strip());
            if (path.isAbsolute() && path.getParent() != null) return path;
            if (path.isAbsolute() && field == defaultFolder) return path;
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

    private void pickFiles() {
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

    private void openSelected(FileTable table) {
        int index = table.getSelectedRow();
        if (index != -1) controller.open(table.items.get(index));
    }

    public void result(Entry item, String text, String original) {
        previous = page;
        result = new ResultView(this, controller, style, item, text, original, () -> navigate(previous));
        body.add(result, Page.RESULT.name());
        showPage(Page.RESULT);
    }

    public void saved(Entry entry) {
        result.saved(entry);
    }

    public void refresh() {
        boolean ready = !controller.busy();
        Settings s = controller.settings();
        queue.update(controller.queue());
        history.update(controller.history());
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
        historyNav.setSelected(page == Page.HISTORY || page == Page.RESULT && previous == Page.HISTORY);
        settingsNav.setSelected(page == Page.SETTINGS);
        for (JComponent c : new JComponent[]{convertNav, historyNav, settingsNav, theme, select, formats,
                chooseFolder, optimize, verify, saveSettings}) c.setEnabled(ready);
        clear.setEnabled(ready && !queue.items.isEmpty());
        clearHistory.setEnabled(ready && !history.items.isEmpty());
        convert.setEnabled(ready && !queue.items.isEmpty());
        cancel.setVisible(controller.converting());
        updateSelection();
        if (result != null) result.enabled(ready);
    }

    private void updateSelection() {
        remove.setEnabled(!controller.busy() && queue.getSelectedRow() != -1);
        updateOpen(queue, open);
        updateOpen(history, openHistory);
    }

    private void updateOpen(FileTable table, JButton button) {
        int row = table.getSelectedRow();
        Entry item = row < 0 || row >= table.items.size() ? null : table.items.get(row);
        boolean detail = item != null && !item.message().isEmpty();
        button.setText(detail ? "Ver detalle" : "Ver resultado");
        button.setEnabled(!controller.busy() && item != null && (detail || item.state() == State.DONE));
    }

    public void progress(int value, int maximum, String text) {
        progress.setMaximum(maximum);
        progress.setValue(value);
        status.setText(text.isBlank() ? value + " de " + maximum + " procesados" : text);
        status.setToolTipText(status.getText());
    }

    public void notice(String text) {
        if (page == Page.RESULT) result.notice(text);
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

    private final class FileTable extends JTable {
        private List<Entry> items = List.of();
        private final boolean records;
        private final String[] headings;

        FileTable(boolean records) {
            this.records = records;
            headings = records ? new String[]{"Archivo", "Fecha", "Formato", "Estado"}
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
                    if (records) return col == 1 ? item.time().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                            : item.format().extension;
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
            if (records) getColumnModel().getColumn(1).setPreferredWidth(160);
            setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
                @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                        boolean focus, int row, int column) {
                    super.getTableCellRendererComponent(table, value, selected, focus, row, column);
                    Entry entry = items.get(row);
                    setBorder(padding(0, 10));
                    setIcon(column == 0 ? Icons.icon(Glyph.DOCUMENT, 18, style.accent) : null);
                    setIconTextGap(9);
                    setForeground(value == State.DONE ? style.success : value == State.ERROR ? style.error
                            : value == State.RUNNING ? style.accent : column == 0 ? style.ink : style.muted);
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
