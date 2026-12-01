package pe.omoda.asistencia;

/** Datos del usuario que inicio sesion (equivale a SESION.cs). */
public final class Sesion {

    public static String codigoUsuario;
    public static String nombreUsuario;
    public static String codigoRol;      // ROL001 = administrador, ROL002 = agente de seguridad
    public static String rol;

    private Sesion() {
    }

    public static boolean esAdministrador() {
        return "ROL001".equals(codigoRol);
    }

    public static void limpiar() {
        codigoUsuario = null;
        nombreUsuario = null;
        codigoRol = null;
        rol = null;
    }
}
