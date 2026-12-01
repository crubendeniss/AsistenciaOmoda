package pe.omoda.asistencia;

/** Error de una regla del negocio (equivale a los RAISERROR de los procedimientos de SQL Server). */
public class NegocioException extends Exception {
    public NegocioException(String mensaje) {
        super(mensaje);
    }
}
