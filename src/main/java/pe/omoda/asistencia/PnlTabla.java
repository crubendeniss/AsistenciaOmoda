package pe.omoda.asistencia;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.sql.SQLException;
import java.util.regex.Pattern;
import javax.swing.RowFilter;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.TableRowSorter;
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
    private final JTextField buscar = new JTextField(20);
    private final JLabel total = new JLabel();
    private TableRowSorter<DefaultTableModel> orden;
    private final JPanel acciones = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    private final java.util.List<JButton> requierenSeleccion = new java.util.ArrayList<>();
    private JTable tabla;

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
        JLabel etiqueta = new JLabel("Buscar");
        etiqueta.setLabelFor(buscar);
        barra.add(etiqueta);
        barra.add(buscar);
        barra.add(btnActualizar);
        barra.add(total);
        buscar.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filtrar(); }
            @Override public void removeUpdate(DocumentEvent e) { filtrar(); }
            @Override public void changedUpdate(DocumentEvent e) { filtrar(); }
        });

        JPanel norte = new JPanel(new BorderLayout(0, 10));
        norte.setOpaque(false);
        norte.add(lbl, BorderLayout.NORTH);
        norte.add(barra, BorderLayout.CENTER);
        acciones.setOpaque(false);
        norte.add(acciones, BorderLayout.SOUTH);
        add(norte, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
    }

    public void refrescar() {
        try {
            Tabla t = consulta.ejecutar();
            DefaultTableModel m = Estilo.modelo(t.columnas(), t.filas());
            tabla = Estilo.tabla(m, -1);
            tabla.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
            tabla.getSelectionModel().addListSelectionListener(e -> actualizarAcciones());
            orden = new TableRowSorter<>(m);
            tabla.setRowSorter(orden);
            scroll.setViewportView(tabla);
            filtrar();
            actualizarAcciones();
        } catch (SQLException ex) {
            Estilo.error(this, ex.getMessage());
        }
    }
    void agregarAccion(String nombre, boolean seleccion, java.util.function.Consumer<String> accion) {
        JButton boton = new JButton(nombre);
        if (seleccion) {
            requierenSeleccion.add(boton);
            boton.setEnabled(false);
        }
        boton.addActionListener(e -> {
            String id = seleccion ? seleccionado() : null;
            if (!seleccion || id != null) {
                accion.accept(id);
            }
        });
        acciones.add(boton);
    }

    private String seleccionado() {
        if (tabla == null || tabla.getSelectedRow() < 0) {
            return null;
        }
        return String.valueOf(tabla.getModel().getValueAt(tabla.convertRowIndexToModel(tabla.getSelectedRow()), 0));
    }

    private void actualizarAcciones() {
        boolean seleccion = seleccionado() != null;
        requierenSeleccion.forEach(boton -> boton.setEnabled(seleccion));
    }

    private void filtrar() {
        if (orden == null) {
            return;
        }
        String texto = buscar.getText().trim();
        orden.setRowFilter(texto.isEmpty() ? null : RowFilter.regexFilter("(?iu)" + Pattern.quote(texto)));
        total.setText(orden.getViewRowCount() + " de " + orden.getModelRowCount());
    }
}
