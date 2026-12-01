package pe.omoda.asistencia;

import java.util.List;

/** Resultado generico de una consulta: nombres de columnas y filas. */
public final class Tabla {

    private final String[] columnas;
    private final List<Object[]> filas;

    public Tabla(String[] columnas, List<Object[]> filas) {
        this.columnas = columnas;
        this.filas = filas;
    }

    public String[] columnas() { return columnas; }
    public List<Object[]> filas() { return filas; }
}
