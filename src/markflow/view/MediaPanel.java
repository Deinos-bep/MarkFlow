package markflow.view;

import java.awt.*;
import java.util.*;
import javax.swing.*;
import markflow.controller.AppController;
import markflow.model.*;
import markflow.model.MediaSettings.Model;
import markflow.model.Settings.Format;
import markflow.service.MediaCatalog;
import markflow.view.Icons.Glyph;
import static markflow.view.Style.*;

final class MediaPanel extends JPanel {
    private final Window owner;
    private final AppController controller;
    private final Style style;
    private final Window.FileTable queue;
    private final JComboBox<Model> models;
    private final JComboBox<String> language;
    private final JComboBox<String> device;
    private final JComboBox<Format> formats;
    private final JLabel modelInfo, count, status, elapsed, message;
    private final JButton transcribe, cancel, remove, clear, open, select, options, folder;
    private final JTextField prompt;
    private final JProgressBar progress = new JProgressBar();
    private long started;
    private final javax.swing.Timer clock = new javax.swing.Timer(500, e -> tick());
    private boolean updating;
    private MediaCatalog current;
    private static final String[] LANGUAGES = ("en zh de es ru ko fr ja pt tr pl ca nl ar sv it id hi fi vi he uk el ms cs "
            + "ro da hu ta no th ur hr bg lt la mi ml cy sk te fa lv bn sr az sl kn et mk br eu is hy ne mn bs kk sq sw gl "
            + "mr pa si km sn yo so af oc ka be tg sd gu am yi lo uz fo ht ps tk nn mt sa lb my bo tl mg as tt haw ln ha ba jw su yue").split(" ");
    private final Map<String, String> codes = new LinkedHashMap<>();

    MediaPanel(Window owner, AppController controller, Style style) {
        super(new BorderLayout(0, 16));
        this.owner = owner;
        this.controller = controller;
        this.style = style;
        setOpaque(false);
        message = style.hint(" ");
        message.setForeground(style.accent);
        select = style.button("Seleccionar archivos", Glyph.PLUS, false, owner::pickFiles);
        JPanel drop = owner.dropArea(style, select, "MP3, WAV, M4A, MP4, MOV y más", 102);
        models = style.combo(new Model[0]);
        models.setPreferredSize(new Dimension(195, 36));
        modelInfo = style.hint(" ");
        modelInfo.setForeground(style.accent);
        language = style.combo(languages());
        language.setMaximumRowCount(12);
        device = style.combo(new String[]{"CPU"});
        formats = style.combo(Format.textFormats());
        prompt = style.field(20);
        prompt.setToolTipText("Términos técnicos o contexto para Whisper. Solo se usa en este lote.");
        options = style.button("Optimizar para IA", Glyph.SPARK, false, this::optimize);
        JPanel controls = style.card(new BorderLayout(0, 12), 16);
        JPanel inputs = panel(new GridLayout(1, 4, 12, 0));
        inputs.add(stack(style.hint("Modelo instalado"), gap(5), models));
        inputs.add(stack(style.hint("Idioma"), gap(5), language));
        inputs.add(stack(style.hint("Dispositivo"), gap(5), device));
        inputs.add(stack(style.hint("Formato de salida"), gap(5), formats));
        controls.add(inputs, BorderLayout.NORTH);
        controls.add(horizontal(stack(style.hint("Contexto o palabras técnicas (opcional)"), gap(5), prompt),
                stack(gap(22), options)));
        folder = style.iconButton(Glyph.FOLDER, "Elegir carpeta de destino", () -> {
            Settings settings = controller.settings();
            var path = owner.pickFolder(settings.folder());
            if (path != null) controller.update(settings.output(path, settings.format(), settings.options()));
        });
        folder.setBorder(padding(4, 9));
        controls.add(horizontal(modelInfo, folder), BorderLayout.SOUTH);
        add(stack(horizontal(style.title("Transcribir audio y video"), message), gap(14), drop, gap(14), controls), BorderLayout.NORTH);

        queue = owner.new FileTable(false, style);
        queue.setTransferHandler(owner.getTransferHandler());
        count = style.heading("Archivos");
        remove = style.iconButton(Glyph.CLOSE, "Quitar seleccionado", () -> controller.remove(queue.getSelectedRow()));
        clear = style.button("Vaciar lista", Glyph.DELETE, false, controller::clearQueue);
        open = style.button("Ver resultado", Glyph.OPEN, false, () -> owner.openSelected(queue));
        JPanel list = style.card(new BorderLayout(0, 8), 14);
        list.add(horizontal(count, row(open, gap(8), remove, gap(8), clear)), BorderLayout.NORTH);
        JScrollPane table = style.scroll(queue);
        table.setTransferHandler(owner.getTransferHandler());
        list.add(table);
        add(list);
        transcribe = style.button("Transcribir", Glyph.ARROW, true, () -> controller.convert(prompt.getText().strip()));
        transcribe.setHorizontalTextPosition(SwingConstants.LEFT);
        transcribe.setBorder(padding(12, 22));
        cancel = style.button("Cancelar", Glyph.STOP, false, controller::cancel);
        status = style.hint("Selecciona archivos para empezar");
        elapsed = style.hint(" ");
        progress.setPreferredSize(new Dimension(240, 6));
        progress.setBorderPainted(false);
        progress.setBackground(style.border);
        progress.setForeground(style.primary);
        add(horizontal(stack(horizontal(status, elapsed), gap(9), progress), row(cancel, gap(10), transcribe)), BorderLayout.SOUTH);

        models.addActionListener(e -> saveOptions());
        language.addActionListener(e -> saveOptions());
        device.addActionListener(e -> saveOptions());
        formats.addActionListener(e -> saveOptions());
    }

    private String[] languages() {
        codes.put("Español", "es");
        codes.put("Inglés", "en");
        codes.put("Automático", "auto");
        Locale spanish = Locale.forLanguageTag("es");
        for (String code : LANGUAGES) {
            if (codes.containsValue(code)) continue;
            String name = Locale.forLanguageTag(code).getDisplayLanguage(spanish);
            codes.put(name + " (" + code + ")", code);
        }
        return codes.keySet().toArray(String[]::new);
    }

    private void saveOptions() {
        if (updating || controller.busy()) return;
        MediaSettings s = controller.settings().media();
        Model model = (Model) models.getSelectedItem();
        if (model == null) return;
        String lang = model.english() ? "en" : codes.get(language.getSelectedItem());
        controller.update(controller.settings().media(new MediaSettings(s.whisper(), s.models(), s.ffmpeg(),
                model.name(), lang, device.getSelectedIndex() == 1, s.timestamps(), s.clean(), s.limit(),
                (Format) formats.getSelectedItem())));
    }

    private void optimize() {
        MediaSettings s = controller.settings().media();
        JCheckBox clean = style.check("Limpiar espacios y saltos de línea", s.clean());
        JCheckBox timestamps = style.check("Incluir marcas de tiempo", s.timestamps());
        JSpinner limit = new JSpinner(new SpinnerNumberModel(s.limit(), 1, 1000000, 100));
        JDialog dialog = new JDialog(owner, "Optimizar transcripción", true);
        JButton apply = style.button("Aplicar", Glyph.CHECK, true, () -> {
            try {
                limit.commitEdit();
            } catch (java.text.ParseException ex) {
                owner.error("El límite debe estar entre 1 y 1 000 000.");
                return;
            }
            controller.update(controller.settings().media(new MediaSettings(s.whisper(), s.models(), s.ffmpeg(),
                    s.model(), s.language(), s.gpu(), timestamps.isSelected(), clean.isSelected(),
                    (Integer) limit.getValue(), s.format())));
            dialog.dispose();
        });
        JPanel content = stack(style.heading("Transcripción"), gap(8), clean, timestamps, gap(18),
                horizontal(style.hint("Tokens estimados por fragmento"), limit), gap(20),
                horizontal(style.hint("El texto original se conserva en el historial."), apply));
        content.setBorder(padding(22, 24));
        dialog.setContentPane(content);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }

    void refresh() {
        boolean ready = !controller.busy();
        MediaCatalog catalog = controller.catalog();
        MediaSettings s = controller.settings().media();
        updating = true;
        if (!catalog.equals(current)) {
            current = catalog;
            models.setModel(new DefaultComboBoxModel<>(catalog.models().toArray(Model[]::new)));
            device.setModel(new DefaultComboBoxModel<>(catalog.gpu() ? new String[]{"CPU", "GPU"} : new String[]{"CPU"}));
        }
        Model model = catalog.selected(s.model());
        models.setSelectedItem(model);
        boolean english = model != null && model.english();
        String code = english ? "en" : s.language();
        language.setSelectedItem(codes.keySet().stream().filter(key -> codes.get(key).equals(code)).findFirst().orElse("Español"));
        formats.setSelectedItem(s.format());
        device.setSelectedIndex(catalog.gpu() && s.gpu() ? 1 : 0);
        updating = false;
        String missing = catalog.missing();
        if (model != null && !s.model().isBlank() && !model.name().equals(s.model())) {
            models.setSelectedItem(null);
            missing = "El modelo guardado no está disponible. Elige otro modelo.";
        }
        modelInfo.setText(!missing.isEmpty() ? missing : model.description() + " · Disponible");
        modelInfo.setToolTipText(missing.isEmpty() ? model.path().toString() : missing);
        folder.setToolTipText("Elegir carpeta de destino · " + controller.settings().folder());
        models.setEnabled(ready && model != null);
        device.setEnabled(ready && catalog.gpu());
        language.setEnabled(ready && !english);
        for (JComponent c : new JComponent[]{formats, prompt, select, options, folder}) c.setEnabled(ready);
        queue.update(controller.queue());
        count.setText("Archivos  ·  " + queue.getRowCount());
        clear.setEnabled(ready && queue.getRowCount() > 0);
        transcribe.setEnabled(ready && queue.getRowCount() > 0 && missing.isEmpty());
        cancel.setVisible(controller.converting());
        if (ready) {
            clock.stop();
            if (queue.getRowCount() == 0 || queue.items.stream().allMatch(e -> e.state() == Entry.State.QUEUED)) {
                status.setText(queue.getRowCount() == 0 ? "Selecciona archivos para empezar" : "Listo para transcribir");
                elapsed.setText(" ");
                progress.setValue(0);
            }
        }
        selection();
    }

    void selection() {
        remove.setEnabled(!controller.busy() && queue.getSelectedRow() >= 0);
        owner.updateOpen(queue, open);
    }

    void progress(int value, int total, String text) {
        if (value == 0 && text.equals("Preparando…")) {
            started = System.nanoTime();
            clock.start();
            tick();
        }
        progress.setMaximum(total * 100);
        progress.setValue(value * 100);
        status.setText(text.isBlank() ? value + " de " + total + " procesados" : text);
    }

    void phase(int index, int total, int percent, String label) {
        status.setText((index + 1) + " de " + total + " · " + label + (percent < 0 ? "" : " " + percent + " %"));
        progress.setValue(index * 100 + (label.equals("Transcribiendo") ? percent : 0));
    }

    private void tick() {
        long seconds = (System.nanoTime() - started) / 1000000000;
        elapsed.setText(String.format("%02d:%02d", seconds / 60, seconds % 60));
    }

    void notice(String text) { message.setText(text); }
    String prompt() { return prompt.getText(); }
    void prompt(String text) { prompt.setText(text); }
}
