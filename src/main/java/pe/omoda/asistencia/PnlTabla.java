package pe.omoda.asistencia;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.sql.SQLException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

/** Panel generico que muestra una lista (personal, ausencias, programacion). */
public class PnlTabla extends JPanel {

    /** Consulta que devuelve la tabla a mostrar. */
    public interface Consulta {
        Tabla ejecutar() throws SQLException;
    }

    private final Consulta consulta;
    private final JScrollPane scroll = new JScrollPane();

    public PnlTabla(String titulo, Consulta consulta) {
        this.consulta = consulta;
        setLayout(new BorderLayout(0, 12));
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        setBackground(Estilo.FONDO);

        JLabel lbl = new JLabel(titulo);
        lbl.setFont(lbl.getFont().deriveFont(Font.BOLD, 22f));
        JButton btnActualizar = Estilo.boton("ACTUALIZAR", Estilo.ROJO);
        btnActualizar.addActionListener(e -> refrescar());

        JPanel barra = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        barra.setOpaque(false);
        barra.add(btnActualizar);

        JPanel norte = new JPanel(new BorderLayout(0, 10));
        norte.setOpaque(false);
        norte.add(lbl, BorderLayout.NORTH);
        norte.add(barra, BorderLayout.CENTER);
        add(norte, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
    }

    public void refrescar() {
        try {
            Tabla t = consulta.ejecutar();
            DefaultTableModel m = Estilo.modelo(t.columnas(), t.filas());
            JTable tabla = Estilo.tabla(m, -1);
            scroll.setViewportView(tabla);
        } catch (SQLException ex) {
            Estilo.error(this, ex.getMessage());
        }
    }
}
