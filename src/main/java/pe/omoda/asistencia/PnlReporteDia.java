package pe.omoda.asistencia;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.File;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;

/** Reporte del dia (equivale a frmReporteDia). */
public class PnlReporteDia extends JPanel {

    private static final String[] COLUMNAS = {"CODIGO", "PERSONAL", "AREA", "TURNO", "HORA PROGRAMADA",
        "HORA INGRESO", "HORA SALIDA", "SITUACION", "COMPUTA", "OBSERVACION"};

    private final AsistenciaDAO dao = new AsistenciaDAO();
    private final JSpinner spFecha = Estilo.selectorFecha(LocalDate.now());
    private final JLabel lblPuntuales = contador("PUNTUALES: 0", new Color(0x1E9E5A));
    private final JLabel lblTardanzas = contador("TARDANZAS: 0", new Color(0xE0A100));
    private final JLabel lblFaltas = contador("FALTAS: 0", new Color(0xD63A3A));
    private final JLabel lblAusencias = contador("AUSENCIAS: 0", new Color(0x2F6FD0));
    private final DefaultTableModel modelo = Estilo.modelo(COLUMNAS, new ArrayList<Object[]>());
    private List<FilaReporte> filas = new ArrayList<>();
    private LocalDate fechaConsultada;

    public PnlReporteDia() {
        setLayout(new BorderLayout(0, 12));
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        setBackground(Estilo.FONDO);

        JLabel titulo = new JLabel("Reporte del día");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 22f));

        JPanel barra = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        barra.setOpaque(false);
        barra.add(new JLabel("FECHA"));
        barra.add(spFecha);
        JButton btnConsultar = Estilo.boton("CONSULTAR", Estilo.ROJO);
        JButton btnPdf = Estilo.boton("EXPORTAR PDF", Estilo.VERDE);
        barra.add(btnConsultar);
        barra.add(btnPdf);

        JPanel contadores = new JPanel(new GridLayout(1, 4, 12, 0));
        contadores.setOpaque(false);
        contadores.add(lblPuntuales);
        contadores.add(lblTardanzas);
        contadores.add(lblFaltas);
        contadores.add(lblAusencias);

        JPanel superior = new JPanel(new BorderLayout(0, 12));
        superior.setOpaque(false);
        superior.add(titulo, BorderLayout.NORTH);
        JPanel medio = new JPanel(new BorderLayout(0, 12));
        medio.setOpaque(false);
        medio.add(barra, BorderLayout.NORTH);
        medio.add(contadores, BorderLayout.CENTER);
        superior.add(medio, BorderLayout.CENTER);
        add(superior, BorderLayout.NORTH);

        JTable tabla = Estilo.tabla(modelo, 7);
        add(new JScrollPane(tabla), BorderLayout.CENTER);

        btnConsultar.addActionListener(e -> consultar());
        btnPdf.addActionListener(e -> exportarPdf());
    }

    private static JLabel contador(String texto, Color color) {
        JLabel l = new JLabel(texto, SwingConstants.CENTER);
        l.setOpaque(true);
        l.setBackground(Color.WHITE);
        l.setForeground(color);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 16f));
        l.setBorder(BorderFactory.createEmptyBorder(14, 10, 14, 10));
        return l;
    }

    private boolean consultar() {
        try {
            LocalDate f = Estilo.fecha(spFecha);
            filas = dao.detalle(f, f);
            fechaConsultada = f;
            modelo.setRowCount(0);
            int pun = 0, tar = 0, fal = 0, aus = 0;
            for (FilaReporte r : filas) {
                modelo.addRow(new Object[]{r.codigo(), r.personal(), r.area(), r.turno(), r.horaProgramada(),
                    r.horaIngreso(), r.horaSalida(), r.situacion(), r.computa(), r.observacion()});
                switch (r.situacion()) {
                    case "PUNTUAL":
                        pun++;
                        break;
                    case "TARDANZA":
                        tar++;
                        break;
                    case "FALTA":
                    case "SALIDA SIN INGRESO":
                        fal++;
                        break;
                    case "DESCANSO":
                    case "PERMISO":
                    case "VACACIONES":
                    case "SALUD":
                    case "ACCIDENTE":
                        aus++;
                        break;
                    default:
                        break;
                }
            }
            lblPuntuales.setText("PUNTUALES: " + pun);
            lblTardanzas.setText("TARDANZAS: " + tar);
            lblFaltas.setText("FALTAS: " + fal);
            lblAusencias.setText("AUSENCIAS: " + aus);
            return true;
        } catch (java.text.ParseException ex) {
            Estilo.aviso(this, "Ingresa una fecha válida en formato DD/MM/AAAA.");
        } catch (SQLException ex) {
            Estilo.error(this, ex.getMessage());
        }
        return false;
    }

    private void exportarPdf() {
        if (!consultar()) {
            return;
        }
        if (filas.isEmpty()) {
            Estilo.aviso(this, "No hay datos para esa fecha.");
            return;
        }
        LocalDate f = fechaConsultada;
        File destino = Estilo.elegirPdf(this, "Asistencia_Dia_" + f.toString().replace("-", "") + ".pdf");
        if (destino == null) {
            return;
        }
        try {
            GeneradorPDF.reporteDia(filas, f, destino.getAbsolutePath());
            Estilo.abrir(destino);
        } catch (Exception ex) {
            Estilo.error(this, "No se pudo generar el PDF: " + ex.getMessage());
        }
    }
}
