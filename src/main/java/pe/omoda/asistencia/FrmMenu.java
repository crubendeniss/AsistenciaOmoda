package pe.omoda.asistencia;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.WindowConstants;

/** Menu principal (equivale a frmMenu): barra lateral y paneles intercambiables. */
public class FrmMenu extends JFrame {

    private final CardLayout cartas = new CardLayout();
    private final JPanel contenido = new JPanel(cartas);
    private final AsistenciaDAO dao = new AsistenciaDAO();
    private final PnlTabla pnlPersonal = new PnlTabla("Personal", dao::listarPersonal);
    private final PnlTabla pnlAusencias = new PnlTabla("Ausencias", dao::listarAusencias);
    private final PnlTabla pnlProgramacion = new PnlTabla("Programación", dao::listarProgramacion);

    public FrmMenu() {
        super("Sistema de Control de Asistencia - Omoda y Jaecoo");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setSize(1250, 720);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        // ----- barra lateral
        JPanel lateral = new JPanel();
        lateral.setLayout(new BoxLayout(lateral, BoxLayout.Y_AXIS));
        lateral.setBackground(Estilo.AZUL);
        lateral.setBorder(BorderFactory.createEmptyBorder(20, 12, 20, 12));
        lateral.setPreferredSize(new Dimension(230, 0));

        JLabel logo = new JLabel("ASISTENCIA");
        logo.setForeground(Color.WHITE);
        logo.setFont(logo.getFont().deriveFont(Font.BOLD, 20f));
        lateral.add(logo);
        JLabel sub = new JLabel("Omoda y Jaecoo");
        sub.setForeground(new Color(0xB8C2D6));
        lateral.add(sub);
        lateral.add(Box.createVerticalStrut(24));

        lateral.add(opcion("Inicio", "inicio"));
        lateral.add(opcion("Registro manual", "registro"));
        lateral.add(opcion("Personal", "personal"));
        lateral.add(opcion("Reporte del día", "dia"));
        lateral.add(opcion("Reporte semanal", "semanal"));
        lateral.add(opcion("Ausencias", "ausencias"));
        lateral.add(opcion("Programación", "programacion"));

        JButton salir = botonLateral("Cerrar sesión");
        salir.addActionListener(e -> {
            Sesion.limpiar();
            dispose();
            new FrmLogin().setVisible(true);
        });
        lateral.add(salir);

        lateral.add(Box.createVerticalGlue());
        JLabel usuario = new JLabel(Sesion.nombreUsuario);
        usuario.setForeground(Color.WHITE);
        usuario.setFont(usuario.getFont().deriveFont(Font.BOLD));
        lateral.add(usuario);
        JLabel rol = new JLabel(Sesion.rol);
        rol.setForeground(new Color(0xB8C2D6));
        lateral.add(rol);
        add(lateral, BorderLayout.WEST);

        // ----- paneles
        JPanel inicio = new JPanel(new BorderLayout());
        inicio.setBackground(Estilo.FONDO);
        JLabel bienvenida = new JLabel("Menú principal", JLabel.LEFT);
        bienvenida.setFont(bienvenida.getFont().deriveFont(Font.BOLD, 22f));
        bienvenida.setBorder(BorderFactory.createEmptyBorder(16, 20, 0, 0));
        inicio.add(bienvenida, BorderLayout.NORTH);

        contenido.add(inicio, "inicio");
        contenido.add(new PnlRegistro(), "registro");
        contenido.add(pnlPersonal, "personal");
        contenido.add(new PnlReporteDia(), "dia");
        contenido.add(new PnlReporteSemanal(), "semanal");
        contenido.add(pnlAusencias, "ausencias");
        contenido.add(pnlProgramacion, "programacion");
        add(contenido, BorderLayout.CENTER);
    }

    private JButton opcion(String texto, String carta) {
        JButton b = botonLateral(texto);
        b.addActionListener(e -> {
            if (carta.equals("personal")) {
                pnlPersonal.refrescar();
            } else if (carta.equals("ausencias")) {
                pnlAusencias.refrescar();
            } else if (carta.equals("programacion")) {
                pnlProgramacion.refrescar();
            }
            cartas.show(contenido, carta);
        });
        return b;
    }

    private static JButton botonLateral(String texto) {
        JButton b = new JButton(texto);
        b.setAlignmentX(0f);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        b.setHorizontalAlignment(JButton.LEFT);
        b.setBackground(Estilo.AZUL);
        b.setForeground(Color.WHITE);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setFont(b.getFont().deriveFont(13f));
        return b;
    }
}
