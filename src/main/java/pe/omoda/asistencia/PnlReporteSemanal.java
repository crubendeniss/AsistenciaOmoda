package pe.omoda.asistencia;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.File;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.table.DefaultTableModel;

/** Reporte semanal (equivale a frmReporteSemanal): resumen por persona y detalle por dia. */
public class PnlReporteSemanal extends JPanel {

    private static final String[] COL_RESUMEN = {"CODIGO", "PERSONAL", "AREA", "PUNTUALES", "TARDANZAS",
        "AUSENCIAS PAGADAS", "FALTAS", "SIN SALIDA", "DIAS COMPUTADOS"};
    private static final String[] COL_DETALLE = {"FECHA", "CODIGO", "PERSONAL", "AREA", "TURNO", "HORA PROGRAMADA",
        "HORA INGRESO", "HORA SALIDA", "SITUACION", "COMPUTA", "OBSERVACION"};

    private final AsistenciaDAO dao = new AsistenciaDAO();
    private final JSpinner spDesde;
    private final JSpinner spHasta;
    private final DefaultTableModel mResumen = Estilo.modelo(COL_RESUMEN, new ArrayList<Object[]>());
    private final DefaultTableModel mDetalle = Estilo.modelo(COL_DETALLE, new ArrayList<Object[]>());
    private List<FilaReporte> detalle = new ArrayList<>();
    private LocalDate desdeConsultado;
    private LocalDate hastaConsultado;
    private List<ResumenPersona> resumen = new ArrayList<>();

    public PnlReporteSemanal() {
        LocalDate hoy = LocalDate.now();
        LocalDate lunes = hoy.minusDays(hoy.getDayOfWeek().getValue() - 1L);   // lunes de la semana actual
        spDesde = Estilo.selectorFecha(lunes);
        spHasta = Estilo.selectorFecha(lunes.plusDays(6));

        setLayout(new BorderLayout(0, 12));
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        setBackground(Estilo.FONDO);

        JLabel titulo = new JLabel("Reporte semanal");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 22f));

        JPanel barra = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        barra.setOpaque(false);
        barra.add(new JLabel("DESDE"));
        barra.add(spDesde);
        barra.add(new JLabel("HASTA"));
        barra.add(spHasta);
        JButton btnConsultar = Estilo.boton("CONSULTAR", Estilo.ROJO);
        JButton btnPdf = Estilo.boton("EXPORTAR PDF", Estilo.VERDE);
        barra.add(btnConsultar);
        barra.add(btnPdf);

        JPanel superior = new JPanel(new BorderLayout(0, 10));
        superior.setOpaque(false);
        superior.add(titulo, BorderLayout.NORTH);
        superior.add(barra, BorderLayout.CENTER);
        add(superior, BorderLayout.NORTH);

        JPanel centro = new JPanel(new GridLayout(2, 1, 0, 12));
        centro.setOpaque(false);
        centro.add(bloque("Resumen por persona", new JScrollPane(Estilo.tabla(mResumen, -1))));
        centro.add(bloque("Detalle por día", new JScrollPane(Estilo.tabla(mDetalle, 8))));
        add(centro, BorderLayout.CENTER);

        btnConsultar.addActionListener(e -> consultar());
        btnPdf.addActionListener(e -> exportarPdf());
    }

    private static JPanel bloque(String texto, JScrollPane contenido) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setOpaque(false);
        JLabel l = new JLabel(texto);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 13f));
        p.add(l, BorderLayout.NORTH);
        p.add(contenido, BorderLayout.CENTER);
        return p;
    }

    private boolean consultar() {
        LocalDate desde;
        LocalDate hasta;
        try {
            desde = Estilo.fecha(spDesde);
            hasta = Estilo.fecha(spHasta);
        } catch (java.text.ParseException ex) {
            Estilo.aviso(this, "Ingresa fechas válidas en formato DD/MM/AAAA.");
            return false;
        }
        if (hasta.isBefore(desde)) {
            Estilo.aviso(this, "La fecha HASTA no puede ser menor que DESDE.");
            return false;
        }
        if (ChronoUnit.DAYS.between(desde, hasta) > 366) {
            Estilo.aviso(this, "El rango máximo es de 367 días.");
            return false;
        }
        try {
            detalle = dao.detalle(desde, hasta);
            desdeConsultado = desde;
            hastaConsultado = hasta;
            resumen = dao.resumen(detalle);
            mResumen.setRowCount(0);
            for (ResumenPersona r : resumen) {
                mResumen.addRow(new Object[]{r.codigo(), r.personal(), r.area(), r.puntuales(), r.tardanzas(),
                    r.ausenciasPagadas(), r.faltas(), r.sinSalida(), r.diasComputados()});
            }
            mDetalle.setRowCount(0);
            for (FilaReporte f : detalle) {
                mDetalle.addRow(new Object[]{Estilo.fmt(f.fecha()), f.codigo(), f.personal(), f.area(), f.turno(),
                    f.horaProgramada(), f.horaIngreso(), f.horaSalida(), f.situacion(), f.computa(), f.observacion()});
            }
            return true;
        } catch (SQLException ex) {
            Estilo.error(this, ex.getMessage());
            return false;
        }
    }

    private void exportarPdf() {
        if (!consultar()) {
            return;
        }
        if (detalle.isEmpty()) {
            Estilo.aviso(this, "No hay datos en ese rango.");
            return;
        }
        LocalDate desde = desdeConsultado;
        LocalDate hasta = hastaConsultado;
        File destino = Estilo.elegirPdf(this, "Asistencia_Semanal_" + desde.toString().replace("-", "") + ".pdf");
        if (destino == null) {
            return;
        }
        try {
            GeneradorPDF.reporteSemanal(resumen, detalle, desde, hasta, destino.getAbsolutePath());
            Estilo.abrir(destino);
        } catch (Exception ex) {
            Estilo.error(this, "No se pudo generar el PDF: " + ex.getMessage());
        }
    }
}
