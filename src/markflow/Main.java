package markflow;

import java.nio.file.*;
import javax.swing.*;
import markflow.controller.AppController;
import markflow.dao.LocalStore;

public final class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                Path data = Path.of(System.getenv("LOCALAPPDATA"), "MarkFlow");
                new AppController(new LocalStore(data)).start();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(null, "No se pudo iniciar MarkFlow. Revisa el acceso a la carpeta de datos local.",
                        "MarkFlow", JOptionPane.ERROR_MESSAGE);
                ex.printStackTrace();
            }
        });
    }
}
