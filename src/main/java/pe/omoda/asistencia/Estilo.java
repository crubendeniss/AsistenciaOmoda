package pe.omoda.asistencia;

import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Font;
import java.io.File;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.text.ParseException;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.SpinnerDateModel;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

/** Colores y ayudas de diseño (equivale a ESTILO.cs). */
public final class Estilo {

    public static final Color AZUL = new Color(0x0F2342);
    public static final Color ROJO = new Color(0xEF4B2D);
    public static final Color VERDE = new Color(0x1E8E2E);
    public static final Color FONDO = new Color(0xF3F5FA);

    private static final DateTimeFormatter DMA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private Estilo() {
    }

    public static JButton boton(String texto, Color fondo) {
        JButton b = new JButton(texto);
        b.setBackground(fondo);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setFont(b.getFont().deriveFont(Font.BOLD));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
        return b;
    }

    public static JSpinner selectorFecha(LocalDate inicial) {
        Date d = Date.from(inicial.atStartOfDay(ZoneId.systemDefault()).toInstant());
        JSpinner s = new JSpinner(new SpinnerDateModel(d, null, null, Calendar.DAY_OF_MONTH));
        JSpinner.DateEditor editor = new JSpinner.DateEditor(s, "dd/MM/yyyy");
        editor.getFormat().setLenient(false);
        editor.getTextField().setFocusLostBehavior(javax.swing.JFormattedTextField.PERSIST);
        editor.getTextField().setColumns(10);
        s.setEditor(editor);
        return s;
    }

    public static LocalDate fecha(JSpinner s) throws ParseException {
        if (!((JSpinner.DateEditor) s.getEditor()).getTextField().getText().matches("[0-9]{2}/[0-9]{2}/[0-9]{4}")) {
            throw new ParseException("Usa el formato DD/MM/AAAA.", 0);
        }
        s.commitEdit();
        return ((Date) s.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    /** Convierte 2026-11-18 en 18/11/2026. */
    public static String fmt(String iso) {
        if (iso == null || iso.isEmpty()) {
            return "";
        }
        return LocalDate.parse(iso).format(DMA);
    }

    public static DefaultTableModel modelo(String[] columnas, List<? extends Object[]> filas) {
        DefaultTableModel m = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };
        for (Object[] f : filas) {
            m.addRow(f);
        }
        return m;
    }

    /** Tabla con cabecera azul y filas coloreadas segun la situacion (columna colSit, o -1 si no hay). */
    public static JTable tabla(DefaultTableModel modelo, int colSit) {
        JTable t = new JTable(modelo);
        t.setRowHeight(26);
        t.setFillsViewportHeight(true);
        t.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        t.setAutoCreateRowSorter(true);
        for (int i = 0; i < t.getColumnCount(); i++) {
            String nombre = t.getColumnName(i);
            int ancho = t.getFontMetrics(t.getFont().deriveFont(Font.BOLD)).stringWidth(nombre) + 32;
            if (nombre.equals("PERSONAL") || nombre.equals("MOTIVO") || nombre.startsWith("OBSERV")) {
                ancho = Math.max(ancho, 220);
            }
            t.getColumnModel().getColumn(i).setPreferredWidth(Math.max(88, ancho));
        }
        t.setShowGrid(true);
        t.setGridColor(new Color(0xD5DAE5));

        JTableHeader h = t.getTableHeader();
        h.setReorderingAllowed(false);
        h.setPreferredSize(new java.awt.Dimension(h.getPreferredSize().width, 30));
        h.setDefaultRenderer(new DefaultTableCellRenderer() {
            {
                setOpaque(true);
            }

            @Override
            public Component getTableCellRendererComponent(JTable tb, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(tb, v, s, f, r, c);
                setBackground(AZUL);
                setForeground(Color.WHITE);
                setFont(getFont().deriveFont(Font.BOLD));
                setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
                return this;
            }
        });

        t.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tb, Object v, boolean sel, boolean foc, int r, int c) {
                Component comp = super.getTableCellRendererComponent(tb, v, sel, foc, r, c);
                if (!sel) {
                    Color bg = (r % 2 == 0) ? Color.WHITE : new Color(0xF6F8FC);
                    if (colSit >= 0) {
                        String s = String.valueOf(tb.getValueAt(r, colSit));
                        if (s.equals("FALTA") || s.equals("SALIDA SIN INGRESO")) {
                            bg = new Color(0xFCE0DC);
                        } else if (s.equals("TARDANZA")) {
                            bg = new Color(0xFFF1CC);
                        } else if (s.equals("PENDIENTE")) {
                            bg = new Color(0xE9ECF2);
                        }
                    }
                    comp.setBackground(bg);
                    comp.setForeground(Color.BLACK);
                }
                setToolTipText(v == null ? null : v.toString());
                return comp;
            }
        });
        return t;
    }

    /** Ventana "Guardar como" para el PDF; devuelve null si se cancela. */
    public static File elegirPdf(Component padre, String nombreSugerido) {
        JFileChooser fc = new JFileChooser();
        fc.setFileFilter(new FileNameExtensionFilter("PDF (*.pdf)", "pdf"));
        fc.setSelectedFile(new File(nombreSugerido));
        if (fc.showSaveDialog(padre) != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        File f = fc.getSelectedFile();
        if (!f.getName().toLowerCase().endsWith(".pdf")) {
            f = new File(f.getParentFile(), f.getName() + ".pdf");
        }
        return f;
    }

    public static void abrir(File f) {
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(f);
            }
        } catch (Exception ex) {
            // si no se puede abrir, el archivo igual quedo guardado
        }
    }

    public static void info(Component padre, String mensaje) {
        JOptionPane.showMessageDialog(padre, mensaje, "Sistema de Asistencia", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void aviso(Component padre, String mensaje) {
        JOptionPane.showMessageDialog(padre, mensaje, "Sistema de Asistencia", JOptionPane.WARNING_MESSAGE);
    }

    public static void error(Component padre, String mensaje) {
        JOptionPane.showMessageDialog(padre, mensaje, "Sistema de Asistencia", JOptionPane.ERROR_MESSAGE);
    }
}
