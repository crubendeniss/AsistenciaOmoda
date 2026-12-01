package pe.omoda.asistencia;

/** Una fila del resumen semanal por persona. */
public final class ResumenPersona {

    private final String codigo, personal, area;
    private final int puntuales, tardanzas, ausenciasPagadas, faltas, sinSalida, diasComputados;

    public ResumenPersona(String codigo, String personal, String area, int puntuales, int tardanzas,
                          int ausenciasPagadas, int faltas, int sinSalida, int diasComputados) {
        this.codigo = codigo;
        this.personal = personal;
        this.area = area;
        this.puntuales = puntuales;
        this.tardanzas = tardanzas;
        this.ausenciasPagadas = ausenciasPagadas;
        this.faltas = faltas;
        this.sinSalida = sinSalida;
        this.diasComputados = diasComputados;
    }

    public String codigo() { return codigo; }
    public String personal() { return personal; }
    public String area() { return area; }
    public int puntuales() { return puntuales; }
    public int tardanzas() { return tardanzas; }
    public int ausenciasPagadas() { return ausenciasPagadas; }
    public int faltas() { return faltas; }
    public int sinSalida() { return sinSalida; }
    public int diasComputados() { return diasComputados; }
}
