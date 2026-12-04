package pe.omoda.asistencia;

import java.io.File;
import java.net.URISyntaxException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.ResultSet;
import java.sql.Statement;

/** Equivale a la clase CONEXION de C#: entrega una conexion a la base SQLite. */
public final class Conexion {

    private static final String RUTA = "data" + File.separator + "asistenciaomoda.db";

    private Conexion() {
    }

    public static Connection getConecta() throws SQLException {
        File archivo = archivoBase();
        if (!archivo.isFile()) {
            throw new SQLException("No se encontró la base de datos: " + archivo.getAbsolutePath());
        }
        Connection cn = DriverManager.getConnection("jdbc:sqlite:" + archivo.getAbsolutePath());
        try (Statement st = cn.createStatement()) {
            st.execute("PRAGMA busy_timeout = 5000");
            migrarUsuarios(st);
            st.execute("PRAGMA foreign_keys = ON");   // SQLite exige activar las llaves foraneas en cada conexion
        } catch (SQLException ex) {
            try {
                cn.close();
            } catch (SQLException cierre) {
                ex.addSuppressed(cierre);
            }
            throw ex;
        }
        return cn;
    }

    private static void migrarUsuarios(Statement st) throws SQLException {
        if (tieneEstadoUsuario(st)) {
            return;
        }
        st.execute("BEGIN IMMEDIATE");
        try {
            if (!tieneEstadoUsuario(st)) {
                st.execute("ALTER TABLE USUARIO ADD COLUMN ACT_USU INTEGER NOT NULL DEFAULT 1 CHECK (ACT_USU IN (0, 1))");
            }
            st.execute("COMMIT");
        } catch (SQLException ex) {
            try {
                st.execute("ROLLBACK");
            } catch (SQLException rollback) {
                ex.addSuppressed(rollback);
            }
            throw ex;
        }
    }

    private static boolean tieneEstadoUsuario(Statement st) throws SQLException {
        try (ResultSet rs = st.executeQuery("PRAGMA table_info(USUARIO)")) {
            while (rs.next()) {
                if ("ACT_USU".equalsIgnoreCase(rs.getString("name"))) {
                    return true;
                }
            }
            return false;
        }
    }

    private static File archivoBase() throws SQLException {
        String configurada = System.getProperty("omoda.db");
        if (configurada != null && !configurada.trim().isEmpty()) {
            return new File(configurada);
        }
        try {
            File origen = new File(Conexion.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            if (origen.isFile()) {
                File carpeta = origen.getParentFile();
                File juntoAlJar = new File(carpeta, RUTA);
                if (juntoAlJar.isFile()) {
                    return juntoAlJar;
                }
                if ("target".equals(carpeta.getName())) {
                    return new File(carpeta.getParentFile(), RUTA);
                }
                return juntoAlJar;
            }
            return new File(RUTA);
        } catch (URISyntaxException ex) {
            throw new SQLException("No se pudo determinar la ruta de la base de datos.", ex);
        }
    }
}
