package pe.omoda.asistencia;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.LinkedHashMap;
import java.util.Map;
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
    private final Map<String, JButton> opciones = new LinkedHashMap<>();
    private final PnlRegistro pnlRegistro = new PnlRegistro();
    private final GestionDAO gestion = new GestionDAO(Sesion.codigoUsuario);
    private final PnlTabla pnlUsuarios = new PnlTabla("Usuarios y roles", gestion::usuarios);
    private final AsistenciaDAO dao = new AsistenciaDAO();
    private final PnlTabla pnlPersonal = new PnlTabla("Personal", dao::listarPersonal);
    private final PnlTabla pnlAusencias = new PnlTabla("Ausencias", dao::listarAusencias);
    private final PnlTabla pnlProgramacion = new PnlTabla("Programación", dao::listarProgramacion);

    public FrmMenu() {
        super("Sistema de Control de Asistencia - Omoda y Jaecoo");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        java.awt.Rectangle pantalla = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getMaximumWindowBounds();
        setSize(Math.min(1250, pantalla.width), Math.min(720, pantalla.height));
        setMinimumSize(new Dimension(Math.min(780, pantalla.width), Math.min(480, pantalla.height)));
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
        lateral.add(opcion("Registrar asistencia", "registro"));
        lateral.add(opcion("Personal", "personal"));
        lateral.add(opcion("Reporte del día", "dia"));
        lateral.add(opcion("Reporte semanal", "semanal"));
        lateral.add(opcion("Ausencias", "ausencias"));
        lateral.add(opcion("Programación", "programacion"));

        if (Sesion.esAdministrador()) {
            lateral.add(opcion("Usuarios y roles", "usuarios"));
            new FormulariosGestion(gestion).configurar(pnlPersonal, pnlAusencias, pnlProgramacion, pnlUsuarios);
        }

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
        JPanel inicio = new JPanel(new BorderLayout(0, 24));
        inicio.setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));
        inicio.setBackground(Estilo.FONDO);
        JLabel bienvenida = new JLabel("Bienvenido, " + Sesion.nombreUsuario, JLabel.LEFT);
        bienvenida.setFont(bienvenida.getFont().deriveFont(Font.BOLD, 22f));
        inicio.add(bienvenida, BorderLayout.NORTH);

        JPanel accesos = new JPanel(new GridLayout(0, 2, 12, 12));
        accesos.setOpaque(false);
        acceso(accesos, "Registrar asistencia", "registro");
        acceso(accesos, "Ver personal", "personal");
        acceso(accesos, "Consultar reporte del día", "dia");
        acceso(accesos, "Consultar reporte semanal", "semanal");
        acceso(accesos, "Ver ausencias", "ausencias");
        acceso(accesos, "Ver programación", "programacion");
        if (Sesion.esAdministrador()) {
            acceso(accesos, "Gestionar usuarios", "usuarios");
        }
        JPanel cuerpo = new JPanel(new BorderLayout());
        cuerpo.setOpaque(false);
        cuerpo.add(accesos, BorderLayout.NORTH);
        inicio.add(cuerpo, BorderLayout.CENTER);

        contenido.add(inicio, "inicio");
        contenido.add(pnlRegistro, "registro");
        contenido.add(pnlPersonal, "personal");
        contenido.add(new PnlReporteDia(), "dia");
        contenido.add(new PnlReporteSemanal(), "semanal");
        contenido.add(pnlAusencias, "ausencias");
        contenido.add(pnlProgramacion, "programacion");
        if (Sesion.esAdministrador()) {
            contenido.add(pnlUsuarios, "usuarios");
        }
        add(contenido, BorderLayout.CENTER);
        navegar("inicio");
    }

    private JButton opcion(String texto, String carta) {
        JButton b = botonLateral(texto);
        opciones.put(carta, b);
        b.addActionListener(e -> navegar(carta));
        return b;
    }

    private void acceso(JPanel panel, String texto, String carta) {
        JButton boton = Estilo.boton(texto, Estilo.AZUL);
        boton.setPreferredSize(new Dimension(200, 58));
        boton.addActionListener(e -> navegar(carta));
        panel.add(boton);
    }

    private void navegar(String carta) {
        switch (carta) {
            case "registro":
                pnlRegistro.cargarPersonal();
                break;
            case "personal":
                pnlPersonal.refrescar();
                break;
            case "ausencias":
                pnlAusencias.refrescar();
                break;
            case "programacion":
                pnlProgramacion.refrescar();
                break;
            case "usuarios":
                pnlUsuarios.refrescar();
                break;
            default:
                break;
        }
        opciones.forEach((id, boton) -> boton.setBackground(
                id.equals(carta) ? new Color(0x284867) : Estilo.AZUL));
        cartas.show(contenido, carta);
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
