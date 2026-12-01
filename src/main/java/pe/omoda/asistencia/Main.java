package pe.omoda.asistencia;

import com.formdev.flatlaf.FlatLightLaf;
import javax.swing.SwingUtilities;

/** Punto de entrada: aplica el diseño moderno y abre el login. */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        FlatLightLaf.setup();
        SwingUtilities.invokeLater(() -> new FrmLogin().setVisible(true));
    }
}
