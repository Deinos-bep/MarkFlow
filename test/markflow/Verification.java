package markflow;

import java.awt.*;
import java.awt.datatransfer.*;
import java.awt.event.WindowEvent;
import java.io.*;
import java.nio.file.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.function.BooleanSupplier;
import javax.swing.*;
import markflow.controller.AppController;
import markflow.dao.LocalStore;
import markflow.model.*;
import markflow.model.Settings.*;
import markflow.service.*;

public final class Verification {
    private static final Path FIXTURES = Path.of("build/fixtures").toAbsolutePath();
    private static final Path EXE = Settings.defaults().executable();
    private static final Path ROOT = Path.of("build/run-" + System.nanoTime()).toAbsolutePath();
    private static final Path OUTPUT = ROOT.resolve("resultados");
    private static AppController app;
    private static final Clipboard clipboard = new Clipboard("Pruebas");
    private static JFrame window;

    public static void main(String[] args) throws Exception {
        try {
            List<ProcessHandle> initial = ProcessHandle.current().descendants().toList();
            text();
            LocalStore store = new LocalStore(ROOT.resolve("datos"));
            check(Files.isRegularFile(EXE), "Configura MARKITDOWN_EXE o añade markitdown.exe a PATH");
            Settings options = new Settings(EXE, OUTPUT, Format.MARKDOWN, Theme.DARK,
                    new Options(true, true, true, true, true, true, true, 2));
            store.save(options);
            check(store.load().equals(options), "Preferencias");
            check(!new Conversion(store).version(EXE).isBlank(), "Versión");
            edt(() -> {
                app = new AppController(store, clipboard);
                app.start();
                window = (JFrame) Frame.getFrames()[0];
            });
            waitFor(() -> !app.busy());
            edt(() -> {
                click("Modo claro");
                check(app.settings().theme() == Theme.LIGHT, "Claro");
                click("Modo oscuro");
                check(app.settings().theme() == Theme.DARK, "Oscuro");
                click("Ir a Configuración");
                click("Verificar");
            });
            waitFor(() -> !app.busy());
            edt(() -> {
                click("Guardar cambios");
                click("Ir a Historial");
                click("Ir a Convertir");
            });
            openDialog("Optimizar para IA");
            edt(() -> find(dialog(), JButton.class, "Aplicar").doClick(0));
            openDialog("Seleccionar archivos");
            edt(() -> {
                JFileChooser chooser = find(dialog(), JFileChooser.class, null);
                chooser.setSelectedFiles(new File[]{FIXTURES.resolve("texto.txt").toFile(), FIXTURES.resolve("informe.pdf").toFile()});
                chooser.approveSelection();
            });
            edt(() -> {
                check(app.queue().size() == 2, "Selección múltiple");
                click("Vaciar lista");
            });
            edt(() -> {
                drop("texto.txt", "texto.txt");
                check(app.queue().size() == 1, "Duplicados");
                click("Quitar seleccionado");
                check(app.queue().isEmpty(), "Quitar");
                drop("texto.txt");
                click("Vaciar lista");
                check(app.queue().isEmpty(), "Vaciar");
                drop("Prueba inicial.html", "informe.pdf", "informe.docx", "hoja.xlsx", "presentación.pptx",
                        "texto.txt", "dañado.pdf", "vacío.txt");
                check(app.queue().size() == 8, "Arrastrar y soltar");
                click("Convertir");
            });
            waitFor(() -> !app.busy());
            edt(() -> {
                for (Entry entry : app.queue()) {
                    System.out.println(entry.input().getFileName() + " " + entry.state() + " " + entry.message());
                    if (entry.state() == Entry.State.DONE) {
                        check(Files.readString(entry.result()).contains("MarkFlow"), "Contenido");
                        check(Files.isRegularFile(store.original(entry.id())), "Original");
                    }
                }
                check(app.queue().stream().filter(e -> e.state() == Entry.State.DONE).count() == 6, "Conversiones");
                check(app.queue().stream().filter(e -> e.state() == Entry.State.ERROR).count() == 2, "Errores");
                check(store.entries().equals(app.history()), "Historial");
                check(Files.exists(OUTPUT.resolve("informe (2).md")), "Nombre único");
                click("Ver resultado");
            });
            waitFor(() -> !app.busy());
            edt(() -> {
                click("Vista Markdown");
                JEditorPane pane = find(window, JEditorPane.class, null);
                check(pane.getText().contains("MarkFlow"), "Vista previa");
                click("Original");
                click("Editor");
                JTextField field = find(window, JTextField.class, null);
                field.setText("markflow");
                click("Buscar siguiente");
                JTextArea area = find(window, JTextArea.class, null);
                check(area.getSelectedText().equals("MarkFlow"), "Búsqueda");
                click("Copiar todo");
                check(clipboard.getData(DataFlavor.stringFlavor).equals(area.getText()), "Copiar todo");
            });
            openDialog("Fragmentos");
            edt(() -> {
                JDialog dialog = dialog();
                check(find(dialog, JSpinner.class, null).getModel() instanceof SpinnerNumberModel, "Fragmentos");
                find(dialog, JButton.class, "Copiar fragmento").doClick(0);
                check(clipboard.getData(DataFlavor.stringFlavor).equals(find(dialog, JTextArea.class, null).getText()), "Copiar fragmento");
                dialog.dispose();
                JTextArea area = find(window, JTextArea.class, null);
                area.append("\nEdición");
            });
            openDialog("Guardar como");
            SwingUtilities.invokeLater(() -> find(dialog(), JButton.class, "Elegir carpeta").doClick(0));
            waitFor(() -> java.util.Arrays.stream(Window.getWindows()).anyMatch(w -> w.isShowing() && find(w, JFileChooser.class, null) != null));
            edt(() -> approveChooser(OUTPUT));
            waitFor(() -> !app.busy());
            edt(() -> {
                check(Files.readString(app.queue().getFirst().result()).contains("Edición"), "Edición");
                click("Volver");
                click("Ir a Historial");
                click("Ver resultado");
            });
            waitFor(() -> !app.busy());
            edt(() -> {
                click("Volver");
            });
            openDialog("Borrar historial");
            edt(() -> find(dialog(), JButton.class, "Aceptar").doClick(0));
            byte[] before = Files.readAllBytes(FIXTURES.resolve("texto.txt"));
            edt(() -> {
                check(store.entries().isEmpty() && Files.exists(OUTPUT.resolve("informe.md")), "Borrado del historial");
                click("Ir a Convertir");
                app.update(app.settings().output(FIXTURES, Format.TEXT, Options.defaults()));
                drop("texto.txt");
                click("Convertir");
            });
            waitFor(() -> !app.busy());
            edt(() -> {
                check(java.util.Arrays.equals(before, Files.readAllBytes(FIXTURES.resolve("texto.txt"))),
                        "Protección de documentos");
                check(!app.queue().getFirst().result().equals(FIXTURES.resolve("texto.txt")), "Salida de texto");
                click("Volver");
                click("Vaciar lista");
                app.update(options);
                drop("informe.pdf", "informe.docx");
                click("Convertir");
            });
            waitFor(Verification::processRunning);
            edt(() -> click("Cancelar"));
            waitFor(() -> !app.busy());
            edt(() -> {
                check(app.queue().stream().allMatch(e -> e.state() == Entry.State.CANCELLED), "Cancelación");
                click("Convertir");
            });
            waitFor(Verification::processRunning);
            edt(() -> window.dispatchEvent(new WindowEvent(window, WindowEvent.WINDOW_CLOSING)));
            waitFor(() -> !window.isDisplayable() && !processRunning());
            waitFor(() -> ProcessHandle.current().descendants().allMatch(initial::contains));
            System.out.println("Pruebas correctas. Datos temporales en " + ROOT);
        } catch (Throwable e) {
            e.printStackTrace();
            System.exit(1);
        }
    }

    private static void text() {
        String original = "# Título\n\n\nA  B\u200b\n| a | b |\n| --- | --- |\n| 1 | 2 |\n~~~\n  código  \n~~~";
        Options options = new Options(true, true, true, true, true, true, true, 3);
        String result = TextTools.optimize(original, options, false);
        check(result.contains("A B\n") && !result.contains("\n\n\n") && result.contains("  código  "), "Limpieza");
        String plain = TextTools.optimize(original, options, true);
        check(!plain.contains("#") && !plain.contains("~~~") && plain.contains("1\t2"), "Texto plano");
        String html = TextTools.html(original + "\n<img src='https://example.org/'>", "#000", "#777");
        check(html.contains("<h1>") && html.contains("<table ") && !html.contains("<img"), "Markdown seguro");
        List<String> parts = TextTools.chunks(result, 3);
        check(String.join("", parts).equals(result) && parts.stream().allMatch(p -> TextTools.stats(p).tokens() <= 3),
                "División en tokens");
        check(TextTools.stats("á € 😊").characters() == 5, "Unicode");
    }

    private static boolean processRunning() {
        return ProcessHandle.current().descendants().anyMatch(p ->
                p.info().command().orElse("").toLowerCase().endsWith("markitdown.exe"));
    }

    private static void drop(String... names) {
        List<File> files = java.util.Arrays.stream(names).map(FIXTURES::resolve).map(Path::toFile).toList();
        Transferable transfer = new Transferable() {
            public DataFlavor[] getTransferDataFlavors() { return new DataFlavor[]{DataFlavor.javaFileListFlavor}; }
            public boolean isDataFlavorSupported(DataFlavor type) { return type.equals(DataFlavor.javaFileListFlavor); }
            public Object getTransferData(DataFlavor type) { return files; }
        };
        check(window.getTransferHandler().importData(new TransferHandler.TransferSupport(window, transfer)), "Transferencia");
    }

    private static JDialog dialog() {
        for (Window w : Window.getWindows()) if (w instanceof JDialog d && d.isShowing()) return d;
        throw new AssertionError("Falta un diálogo");
    }

    private static void click(String name) {
        JButton b = find(window, JButton.class, name);
        check(b != null && b.isEnabled(), "Botón " + name);
        b.doClick(0);
    }

    private static <T extends Component> T find(Component root, Class<T> type, String name) {
        if (!root.isShowing()) return null;
        if (type.isInstance(root) && (name == null || name.equals(root.getName()) ||
                root instanceof JButton b && name.equals(b.getText()) && !name.equals("Convertir"))) return type.cast(root);
        if (root instanceof Container container) {
            for (Component c : container.getComponents()) {
                T match = find(c, type, name);
                if (match != null) return match;
            }
        }
        return null;
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void waitFor(BooleanSupplier condition) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(120);
        while (System.nanoTime() < deadline) {
            FutureTask<Boolean> check = new FutureTask<>(condition::getAsBoolean);
            SwingUtilities.invokeAndWait(check);
            if (check.get()) return;
            Thread.sleep(20);
        }
        throw new AssertionError("Tiempo de espera agotado");
    }

    private interface Checked { void run() throws Exception; }

    private static void approveChooser(Path location) {
        JFileChooser chooser = find(dialog(), JFileChooser.class, null);
        chooser.setSelectedFile(location.toFile());
        chooser.approveSelection();
    }

    private static void openDialog(String name) throws Exception {
        SwingUtilities.invokeLater(() -> click(name));
        waitFor(() -> java.util.Arrays.stream(Window.getWindows()).anyMatch(w -> w instanceof JDialog && w.isShowing()));
    }

    private static void edt(Checked action) throws Exception {
        FutureTask<Void> task = new FutureTask<>(() -> { action.run(); return null; });
        SwingUtilities.invokeLater(task);
        task.get(15, TimeUnit.SECONDS);
    }
}
