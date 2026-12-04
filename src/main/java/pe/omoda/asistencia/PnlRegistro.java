package pe.omoda.asistencia;

import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.ArrayList;
import java.util.Locale;
import java.text.Normalizer;
import javax.swing.JOptionPane;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

/** Registro de ingreso/salida (equivale a frmRegistroAsistencia, con SP_REGISTRARASISTENCIA). */
public class PnlRegistro extends JPanel {

    private final AsistenciaDAO dao = new AsistenciaDAO();
    private final JComboBox<Persona> cboPersonal = new JComboBox<>();
    private final List<Persona> personal = new ArrayList<>();
    private final JTextField buscar = new JTextField(24);
    private final VistaBiometrica vista = new VistaBiometrica();
    private final JButton btnRegistrar = Estilo.boton("Registrar", Estilo.VERDE);

    private static final class Persona {
        private final String codigo;
        private final String nombre;

        private Persona(String codigo, String nombre) {
            this.codigo = codigo;
            this.nombre = nombre;
        }

        @Override
        public String toString() {
            return codigo + " · " + nombre;
        }
    }
    private final JComboBox<String> cboTipo = new JComboBox<>(new String[]{"INGRESO", "SALIDA"});
    private final JComboBox<String> cboMetodo = new JComboBox<>();
    private final JTextField txtFecha = new JTextField(10);
    private final JTextField txtHora = new JTextField(8);
    private final JTextField txtObs = new JTextField(30);

    public PnlRegistro() {
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        setBackground(Estilo.FONDO);

        JLabel titulo = new JLabel("Registro de asistencia");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 22f));
        add(titulo, BorderLayout.NORTH);

        if (Sesion.esAdministrador()) {
            cboMetodo.addItem("MANUAL");
        }
        cboMetodo.addItem("FACIAL");
        cboMetodo.addItem("HUELLA");
        cboMetodo.setRenderer(new javax.swing.DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> lista,
                    Object valor, int i, boolean seleccionado, boolean foco) {
                String texto = "MANUAL".equals(valor) ? "Manual" : "Simulación de " + valor;
                return super.getListCellRendererComponent(lista, texto, i, seleccionado, foco);
            }
        });

        txtFecha.setToolTipText("AAAA-MM-DD (fecha de la tablilla)");
        txtHora.setToolTipText("HH:MM:SS (hora de la tablilla)");

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(8, 6, 8, 6);
        c.anchor = GridBagConstraints.WEST;
        fila(form, c, 0, "Buscar por código o nombre", buscar);
        fila(form, c, 1, "Personal", cboPersonal);
        fila(form, c, 2, "TIPO", cboTipo);
        fila(form, c, 3, "MÉTODO", cboMetodo);
        fila(form, c, 4, "FECHA (AAAA-MM-DD)", txtFecha);
        fila(form, c, 5, "HORA (HH:MM:SS)", txtHora);
        fila(form, c, 6, "OBSERVACIÓN / MOTIVO", txtObs);

        JLabel ayuda = new JLabel("Facial y huella usan la hora del equipo sin lectura biométrica.");
        fila(form, c, 7, "", ayuda);
        c.gridx = 1;
        c.gridy = 8;
        form.add(btnRegistrar, c);

        JPanel envoltorio = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT));
        envoltorio.setOpaque(false);
        envoltorio.add(form);
        JPanel cuerpo = new JPanel(new BorderLayout(12, 0));
        cuerpo.setOpaque(false);
        cuerpo.add(envoltorio, BorderLayout.CENTER);
        cuerpo.add(vista, BorderLayout.EAST);
        add(new javax.swing.JScrollPane(cuerpo), BorderLayout.CENTER);

        buscar.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filtrarPersonal(); }
            @Override public void removeUpdate(DocumentEvent e) { filtrarPersonal(); }
            @Override public void changedUpdate(DocumentEvent e) { filtrarPersonal(); }
        });
        cboPersonal.addActionListener(e -> actualizarVista());
        cboMetodo.addActionListener(e -> actualizarCampos());
        btnRegistrar.addActionListener(e -> registrar());
        actualizarCampos();
        btnRegistrar.setEnabled(false);
    }

    private static void fila(JPanel p, GridBagConstraints c, int y, String etiqueta, java.awt.Component campo) {
        c.gridy = y;
        c.gridx = 0;
        p.add(new JLabel(etiqueta), c);
        c.gridx = 1;
        p.add(campo, c);
    }

    private void actualizarCampos() {
        boolean manual = "MANUAL".equals(cboMetodo.getSelectedItem());
        vista.setVisible(!manual);
        actualizarVista();
        txtFecha.setEnabled(manual);
        txtHora.setEnabled(manual);
        txtObs.setEnabled(manual);
        if (!manual) {
            txtFecha.setText("");
            txtHora.setText("");
            txtObs.setText("");
        }
    }

    public void cargarPersonal() {
        personal.clear();
        try {
            for (String[] p : dao.personalActivo()) {
                personal.add(new Persona(p[0], p[1]));
            }
        } catch (SQLException ex) {
            Estilo.error(this, ex.getMessage());
        }
        filtrarPersonal();
    }

    private void filtrarPersonal() {
        Persona anterior = (Persona) cboPersonal.getSelectedItem();
        String terminos = normalizar(buscar.getText().trim());
        javax.swing.DefaultComboBoxModel<Persona> modelo = new javax.swing.DefaultComboBoxModel<>();
        Persona seleccion = null;
        for (Persona persona : personal) {
            if (normalizar(persona.toString()).contains(terminos)) {
                modelo.addElement(persona);
                if (anterior != null && anterior.codigo.equals(persona.codigo)) {
                    seleccion = persona;
                }
            }
        }
        cboPersonal.setModel(modelo);
        if (seleccion != null) {
            cboPersonal.setSelectedItem(seleccion);
        }
        actualizarVista();
    }

    private static String normalizar(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    private void actualizarVista() {
        Persona persona = (Persona) cboPersonal.getSelectedItem();
        btnRegistrar.setEnabled(persona != null);
        vista.actualizar((String) cboMetodo.getSelectedItem(), persona == null ? null : persona.toString());
    }

    private void registrar() {
        if (cboPersonal.getSelectedItem() == null) {
            return;
        }
        Persona persona = (Persona) cboPersonal.getSelectedItem();
        String tipo = (String) cboTipo.getSelectedItem();
        String metodo = (String) cboMetodo.getSelectedItem();
        LocalDate fec = null;
        LocalTime hor = null;
        try {
            if ("MANUAL".equals(metodo)) {
                if (!txtFecha.getText().trim().isEmpty()) {
                    fec = LocalDate.parse(txtFecha.getText().trim());
                }
                if (!txtHora.getText().trim().isEmpty()) {
                    hor = LocalTime.parse(txtHora.getText().trim());
                }
            }
            String mensaje;
            if ("MANUAL".equals(metodo)) {
                mensaje = dao.registrarAsistencia(persona.codigo, Sesion.codigoUsuario, tipo, metodo,
                        txtObs.getText().trim(), fec, hor);
            } else {
                String detalle = persona + "\n" + tipo + " · " + metodo
                        + "\nSe guardará una marca simulada con la hora del equipo.";
                if (JOptionPane.showConfirmDialog(this, detalle, "Confirmar asistencia simulada",
                        JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) != JOptionPane.YES_OPTION) {
                    return;
                }
                mensaje = dao.simularAsistencia(persona.codigo, Sesion.codigoUsuario, tipo, metodo);
            }
            Estilo.info(this, mensaje);
        } catch (DateTimeParseException ex) {
            Estilo.aviso(this, "Escribe la fecha como AAAA-MM-DD y la hora como HH:MM:SS.");
        } catch (NegocioException ex) {
            Estilo.aviso(this, ex.getMessage());
        } catch (SQLException ex) {
            Estilo.error(this, ex.getMessage());
        }
    }
}
