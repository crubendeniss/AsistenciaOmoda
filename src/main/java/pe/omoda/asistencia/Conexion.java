package pe.omoda.asistencia;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/** Equivale a la clase CONEXION de C#: entrega una conexion a la base SQLite. */
public final class Conexion {

    // Ruta relativa a la carpeta del proyecto (NetBeans ejecuta desde ahi)
    private static final String RUTA = "data" + File.separator + "asistenciaomoda.db";

    private Conexion() {
    }

    public static Connection getConecta() throws SQLException {
        File archivo = new File(RUTA);
        if (!archivo.exists()) {
            throw new SQLException("No se encontró la base de datos: " + archivo.getAbsolutePath());
        }
        Connection cn = DriverManager.getConnection("jdbc:sqlite:" + archivo.getAbsolutePath());
        try (Statement st = cn.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");   // SQLite exige activar las llaves foraneas en cada conexion
        }
        return cn;
    }
}
