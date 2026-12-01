package pe.omoda.asistencia;

/** Una fila del detalle diario (lo que devolvia dbo.FN_ASISTENCIADIA). */
public final class FilaReporte {

    private final String fecha, codigo, personal, area, turno, horaProgramada, horaIngreso, horaSalida,
            situacion, computa, observacion;

    public FilaReporte(String fecha, String codigo, String personal, String area, String turno,
                       String horaProgramada, String horaIngreso, String horaSalida,
                       String situacion, String computa, String observacion) {
        this.fecha = fecha;
        this.codigo = codigo;
        this.personal = personal;
        this.area = area;
        this.turno = turno;
        this.horaProgramada = horaProgramada;
        this.horaIngreso = horaIngreso;
        this.horaSalida = horaSalida;
        this.situacion = situacion;
        this.computa = computa;
        this.observacion = observacion;
    }

    public String fecha() { return fecha; }
    public String codigo() { return codigo; }
    public String personal() { return personal; }
    public String area() { return area; }
    public String turno() { return turno; }
    public String horaProgramada() { return horaProgramada; }
    public String horaIngreso() { return horaIngreso; }
    public String horaSalida() { return horaSalida; }
    public String situacion() { return situacion; }
    public String computa() { return computa; }
    public String observacion() { return observacion; }
}
