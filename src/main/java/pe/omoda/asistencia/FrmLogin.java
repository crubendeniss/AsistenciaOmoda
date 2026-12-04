package pe.omoda.asistencia;

import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.WindowConstants;

/** Inicio de sesion (equivale a frmLogin). */
public class FrmLogin extends JFrame {

    private final AsistenciaDAO dao = new AsistenciaDAO();
    private final JTextField txtUsuario = new JTextField(18);
    private final JPasswordField txtClave = new JPasswordField(18);

    public FrmLogin() {
        super("Sistema de Control de Asistencia - Omoda y Jaecoo");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);

        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(8, 6, 8, 6);
        c.gridx = 0;
        c.gridwidth = 2;

        JLabel titulo = new JLabel("ASISTENCIA", JLabel.CENTER);
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 26f));
        titulo.setForeground(Estilo.AZUL);
        c.gridy = 0;
        p.add(titulo, c);
        JLabel sub = new JLabel("Omoda y Jaecoo", JLabel.CENTER);
        c.gridy = 1;
        p.add(sub, c);

        c.gridwidth = 1;
        c.gridy = 2;
        p.add(new JLabel("USUARIO"), c);
        c.gridx = 1;
        p.add(txtUsuario, c);
        c.gridx = 0;
        c.gridy = 3;
        p.add(new JLabel("CLAVE"), c);
        c.gridx = 1;
        p.add(txtClave, c);

        JButton btn = Estilo.boton("INGRESAR", Estilo.ROJO);
        c.gridx = 0;
        c.gridy = 4;
        c.gridwidth = 2;
        p.add(btn, c);

        btn.addActionListener(e -> ingresar());
        txtClave.addActionListener(e -> ingresar());
        getRootPane().setDefaultButton(btn);

        setContentPane(p);
        pack();
        setLocationRelativeTo(null);
    }

    private void ingresar() {
        char[] clave = txtClave.getPassword();
        try {
            String[] u = dao.validarLogin(txtUsuario.getText().trim(), clave);
            if (u == null) {
                Estilo.aviso(this, "Usuario o clave incorrectos.");
                return;
            }
            Sesion.codigoUsuario = u[0];
            Sesion.nombreUsuario = u[1];
            Sesion.codigoRol = u[2];
            Sesion.rol = u[3];
            new FrmMenu().setVisible(true);
            dispose();
        } catch (SQLException ex) {
            Estilo.error(this, ex.getMessage());
        } finally {
            java.util.Arrays.fill(clave, '\0');
        }
    }
}
