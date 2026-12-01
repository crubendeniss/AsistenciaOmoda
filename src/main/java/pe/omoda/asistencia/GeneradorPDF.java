package pe.omoda.asistencia;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import java.awt.Color;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Genera los PDF de los reportes con OpenPDF (equivale a GeneradorPDF.cs con iTextSharp). */
public final class GeneradorPDF {

    private static final DateTimeFormatter DMA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Font TITULO = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
    private static final Font SUBTITULO = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11);
    private static final Font CABECERA = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, Font.NORMAL, Color.WHITE);
    private static final Font TEXTO = FontFactory.getFont(FontFactory.HELVETICA, 8);

    private GeneradorPDF() {
    }

    // REPORTE DEL DIA
    public static void reporteDia(List<FilaReporte> filas, LocalDate fecha, String ruta) throws IOException {
        Document doc = new Document(PageSize.A4.rotate(), 25, 25, 25, 25);
        try {
            PdfWriter.getInstance(doc, new FileOutputStream(ruta));
            doc.open();
            doc.add(new Paragraph("OMODA Y JAECOO - REPORTE DE ASISTENCIA DEL DIA", TITULO));
            doc.add(new Paragraph("Fecha: " + fecha.format(DMA), SUBTITULO));
            doc.add(new Paragraph(" "));
            String[] cab = {"CODIGO", "PERSONAL", "AREA", "TURNO", "HORA PROGRAMADA", "HORA INGRESO",
                "HORA SALIDA", "SITUACION", "COMPUTA", "OBSERVACION"};
            doc.add(tabla(cab, filasDia(filas), 7));
        } catch (DocumentException ex) {
            throw new IOException(ex.getMessage(), ex);
        } finally {
            if (doc.isOpen()) {
                doc.close();
            }
        }
    }

    // REPORTE SEMANAL (RESUMEN + DETALLE)
    public static void reporteSemanal(List<ResumenPersona> resumen, List<FilaReporte> detalle,
                                      LocalDate desde, LocalDate hasta, String ruta) throws IOException {
        Document doc = new Document(PageSize.A4.rotate(), 25, 25, 25, 25);
        try {
            PdfWriter.getInstance(doc, new FileOutputStream(ruta));
            doc.open();
            doc.add(new Paragraph("OMODA Y JAECOO - REPORTE SEMANAL DE ASISTENCIA", TITULO));
            doc.add(new Paragraph("Del " + desde.format(DMA) + " al " + hasta.format(DMA), SUBTITULO));
            doc.add(new Paragraph(" "));
            doc.add(new Paragraph("Resumen por persona", SUBTITULO));
            doc.add(new Paragraph(" "));
            String[] cabResumen = {"CODIGO", "PERSONAL", "AREA", "PUNTUALES", "TARDANZAS",
                "AUSENCIAS PAGADAS", "FALTAS", "SIN SALIDA", "DIAS COMPUTADOS"};
            List<String[]> filasResumen = new java.util.ArrayList<>();
            for (ResumenPersona r : resumen) {
                filasResumen.add(new String[]{r.codigo(), r.personal(), r.area(), String.valueOf(r.puntuales()),
                    String.valueOf(r.tardanzas()), String.valueOf(r.ausenciasPagadas()), String.valueOf(r.faltas()),
                    String.valueOf(r.sinSalida()), String.valueOf(r.diasComputados())});
            }
            doc.add(tabla(cabResumen, filasResumen, -1));

            doc.newPage();
            doc.add(new Paragraph("Detalle por dia", SUBTITULO));
            doc.add(new Paragraph(" "));
            String[] cabDetalle = {"FECHA", "CODIGO", "PERSONAL", "AREA", "TURNO", "HORA PROGRAMADA",
                "HORA INGRESO", "HORA SALIDA", "SITUACION", "COMPUTA", "OBSERVACION"};
            List<String[]> filasDetalle = new java.util.ArrayList<>();
            for (FilaReporte f : detalle) {
                filasDetalle.add(new String[]{Estilo.fmt(f.fecha()), f.codigo(), f.personal(), f.area(), f.turno(),
                    f.horaProgramada(), f.horaIngreso(), f.horaSalida(), f.situacion(), f.computa(), f.observacion()});
            }
            doc.add(tabla(cabDetalle, filasDetalle, 8));
        } catch (DocumentException ex) {
            throw new IOException(ex.getMessage(), ex);
        } finally {
            if (doc.isOpen()) {
                doc.close();
            }
        }
    }

    private static List<String[]> filasDia(List<FilaReporte> filas) {
        List<String[]> lista = new java.util.ArrayList<>();
        for (FilaReporte f : filas) {
            lista.add(new String[]{f.codigo(), f.personal(), f.area(), f.turno(), f.horaProgramada(),
                f.horaIngreso(), f.horaSalida(), f.situacion(), f.computa(), f.observacion()});
        }
        return lista;
    }

    // TABLA GENERICA (colSit = columna de la situacion para pintar las filas, o -1)
    private static PdfPTable tabla(String[] cabecera, List<String[]> filas, int colSit) {
        PdfPTable t = new PdfPTable(cabecera.length);
        t.setWidthPercentage(100);
        t.setHeaderRows(1);   // repite la cabecera en cada pagina
        for (String c : cabecera) {
            PdfPCell celda = new PdfPCell(new Phrase(c, CABECERA));
            celda.setBackgroundColor(new Color(40, 40, 40));
            celda.setPadding(4);
            t.addCell(celda);
        }
        for (String[] fila : filas) {
            Color fondo = null;
            if (colSit >= 0) {
                String s = fila[colSit];
                if (s.equals("FALTA") || s.equals("SALIDA SIN INGRESO")) {
                    fondo = new Color(255, 200, 200);
                } else if (s.equals("TARDANZA")) {
                    fondo = new Color(255, 235, 170);
                }
            }
            for (String valor : fila) {
                PdfPCell celda = new PdfPCell(new Phrase(valor, TEXTO));
                celda.setPadding(3);
                if (fondo != null) {
                    celda.setBackgroundColor(fondo);
                }
                t.addCell(celda);
            }
        }
        return t;
    }
}
