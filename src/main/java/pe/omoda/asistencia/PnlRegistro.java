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
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

/** Registro de ingreso/salida (equivale a frmRegistroAsistencia, con SP_REGISTRARASISTENCIA). */
public class PnlRegistro extends JPanel {

    private final AsistenciaDAO dao = new AsistenciaDAO();
    private final JComboBox<String> cboPersonal = new JComboBox<>();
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

        cboMetodo.addItem("FACIAL");
        cboMetodo.addItem("HUELLA");
        if (Sesion.esAdministrador()) {
            cboMetodo.addItem("MANUAL");      // solo el administrador puede hacer un registro manual
        }

        txtFecha.setToolTipText("AAAA-MM-DD (fecha de la tablilla)");
        txtHora.setToolTipText("HH:MM:SS (hora de la tablilla)");

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(8, 6, 8, 6);
        c.anchor = GridBagConstraints.WEST;
        fila(form, c, 0, "PERSONAL", cboPersonal);
        fila(form, c, 1, "TIPO", cboTipo);
        fila(form, c, 2, "MÉTODO", cboMetodo);
        fila(form, c, 3, "FECHA (AAAA-MM-DD)", txtFecha);
        fila(form, c, 4, "HORA (HH:MM:SS)", txtHora);
        fila(form, c, 5, "OBSERVACIÓN / MOTIVO", txtObs);

        JButton btn = Estilo.boton("REGISTRAR", Estilo.VERDE);
        c.gridx = 1;
        c.gridy = 6;
        form.add(btn, c);

        JPanel envoltorio = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT));
        envoltorio.setOpaque(false);
        envoltorio.add(form);
        add(envoltorio, BorderLayout.CENTER);

        cboMetodo.addActionListener(e -> actualizarCampos());
        btn.addActionListener(e -> registrar());
        actualizarCampos();
        cargarPersonal();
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
        try {
            cboPersonal.removeAllItems();
            List<String[]> lista = dao.personalActivo();
            for (String[] p : lista) {
                cboPersonal.addItem(p[0] + " - " + p[1]);
            }
        } catch (SQLException ex) {
            Estilo.error(this, ex.getMessage());
        }
    }

    private void registrar() {
        if (cboPersonal.getSelectedItem() == null) {
            return;
        }
        String per = ((String) cboPersonal.getSelectedItem()).substring(0, 6);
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
            String mensaje = dao.registrarAsistencia(per, Sesion.codigoUsuario, tipo, metodo, txtObs.getText().trim(), fec, hor);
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
