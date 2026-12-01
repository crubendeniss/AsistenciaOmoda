package pe.omoda.asistencia;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

final class GestionDAO {
    enum Modulo {
        PERSONAL("IDE_PER", "PER"),
        AUSENCIA("IDE_AUS", "AUS"),
        PROGRAMACION("IDE_PRO", "PRO"),
        USUARIO("IDE_USU", "USU");

        final String columnaId;
        final String prefijo;

        Modulo(String columnaId, String prefijo) {
            this.columnaId = columnaId;
            this.prefijo = prefijo;
        }
    }

    enum Catalogo {
        AREAS("SELECT IDE_ARE, NOM_ARE FROM AREA ORDER BY NOM_ARE"),
        TURNOS("SELECT IDE_TUR, NOM_TUR FROM TURNO ORDER BY NOM_TUR"),
        ROLES("SELECT IDE_ROL, NOM_ROL FROM ROL ORDER BY NOM_ROL"),
        PERSONAS("SELECT IDE_PER, NOM_PER || ' ' || APE_PER FROM PERSONAL WHERE IDE_EST = 'ACT' OR IDE_PER = ? "
                + "ORDER BY APE_PER, NOM_PER");

        final String sql;

        Catalogo(String sql) {
            this.sql = sql;
        }
    }

    static final class Opcion {
        final String id;
        private final String nombre;

        Opcion(String id, String nombre) {
            this.id = id;
            this.nombre = nombre;
        }

        @Override
        public String toString() {
            return nombre;
        }
    }

    private final String operador;

    GestionDAO(String operador) {
        this.operador = operador;
    }

    List<Opcion> opciones(Catalogo catalogo, String personaActual) throws SQLException {
        List<Opcion> lista = new ArrayList<>();
        try (Connection cn = Conexion.getConecta(); PreparedStatement ps = cn.prepareStatement(catalogo.sql)) {
            if (catalogo == Catalogo.PERSONAS) {
                ps.setString(1, personaActual);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String id = rs.getString(1);
                    String nombre = rs.getString(2);
                    lista.add(new Opcion(id, catalogo == Catalogo.PERSONAS ? id + " · " + nombre : nombre));
                }
            }
        }
        return lista;
    }

    Tabla usuarios() throws SQLException {
        List<Object[]> filas = new ArrayList<>();
        try (Connection cn = Conexion.getConecta();
             PreparedStatement consulta = cn.prepareStatement("SELECT U.IDE_USU, U.LOG_USU, "
                     + "U.NOM_USU || ' ' || U.APE_USU, R.NOM_ROL, U.ACT_USU "
                     + "FROM USUARIO U JOIN ROL R ON R.IDE_ROL = U.IDE_ROL "
                     + "WHERE EXISTS (SELECT 1 FROM USUARIO WHERE IDE_USU = ? AND ACT_USU = 1 AND IDE_ROL = 'ROL001') "
                     + "ORDER BY U.LOG_USU COLLATE NOCASE")) {
            consulta.setString(1, operador);
            try (ResultSet rs = consulta.executeQuery()) {
                while (rs.next()) {
                    filas.add(new Object[]{rs.getString(1), rs.getString(2), rs.getString(3),
                        rs.getString(4), rs.getInt(5) == 1 ? "ACTIVO" : "INACTIVO"});
                }
            }
        }
        return new Tabla(new String[]{"CÓDIGO", "USUARIO", "NOMBRE", "ROL", "ESTADO"}, filas);
    }

    String[] editar(Modulo modulo, String id) throws SQLException, NegocioException {
        String columnas;
        switch (modulo) {
            case PERSONAL:
                columnas = "DNI_PER, NOM_PER, APE_PER, IDE_ARE, IDE_TUR, TIP_PER, DIA_DES";
                break;
            case AUSENCIA:
                columnas = "IDE_PER, TIP_AUS, FEC_INI, FEC_FIN, MOT_AUS";
                break;
            case PROGRAMACION:
                columnas = "IDE_PER, TIP_PRO, FEC_PRO, OBS_PRO";
                break;
            case USUARIO:
                columnas = "IDE_ROL";
                break;
            default:
                throw new AssertionError(modulo);
        }
        try (Connection cn = Conexion.getConecta()) {
            exigirAdmin(cn);
            try (PreparedStatement ps = cn.prepareStatement("SELECT " + columnas + " FROM " + modulo.name()
                    + " WHERE " + modulo.columnaId + " = ?")) {
                ps.setString(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new NegocioException("El registro ya no existe.");
                    }
                    String[] valores = new String[rs.getMetaData().getColumnCount()];
                    for (int i = 0; i < valores.length; i++) {
                        valores[i] = rs.getString(i + 1);
                    }
                    return valores;
                }
            }
        }
    }

    void guardarPersonal(String id, String dni, String nombres, String apellidos, String area,
                         String turno, String tipo, String descanso) throws SQLException, NegocioException {
        if (!dni.matches("[0-9]{8}")) {
            throw new NegocioException("El DNI debe tener ocho dígitos.");
        }
        obligatorio(nombres, "nombres");
        obligatorio(apellidos, "apellidos");
        obligatorio(area, "área");
        obligatorio(turno, "turno");
        if (!"TITULAR".equals(tipo) && !"RELEVO".equals(tipo)) {
            throw new NegocioException("Selecciona un tipo de personal.");
        }
        if (descanso != null && !descanso.matches("[1-7]")) {
            throw new NegocioException("Selecciona un día de descanso válido.");
        }
        Integer dia = descanso == null ? null : Integer.valueOf(descanso);
        escribir(cn -> {
            String codigo = id == null ? siguienteId(cn, Modulo.PERSONAL) : id;
            String sql = id == null
                    ? "INSERT INTO PERSONAL (DNI_PER, NOM_PER, APE_PER, IDE_ARE, IDE_TUR, TIP_PER, DIA_DES, IDE_PER, IDE_EST)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'ACT')"
                    : "UPDATE PERSONAL SET DNI_PER=?, NOM_PER=?, APE_PER=?, IDE_ARE=?, IDE_TUR=?, TIP_PER=?, DIA_DES=?"
                        + " WHERE IDE_PER=?";
            aplicar(cn, sql, dni, nombres, apellidos, area, turno, tipo, dia, codigo);
        });
    }

    void guardarAusencia(String id, String persona, String tipo, LocalDate desde, LocalDate hasta, String motivo)
            throws SQLException, NegocioException {
        obligatorio(persona, "personal");
        obligatorio(motivo, "motivo");
        if (desde == null || hasta == null || hasta.isBefore(desde)) {
            throw new NegocioException("La fecha final debe ser igual o posterior a la inicial.");
        }
        escribir(cn -> {
            try (PreparedStatement ps = cn.prepareStatement("SELECT 1 FROM AUSENCIA "
                    + "WHERE IDE_PER = ? AND FEC_INI <= ? AND FEC_FIN >= ? AND IDE_AUS <> ?")) {
                ps.setString(1, persona);
                ps.setString(2, hasta.toString());
                ps.setString(3, desde.toString());
                ps.setString(4, id == null ? "" : id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        throw new NegocioException("Ya hay una ausencia en ese periodo para esta persona.");
                    }
                }
            }
            if (id == null) {
                aplicar(cn, "INSERT INTO AUSENCIA (IDE_AUS, IDE_PER, IDE_USU, TIP_AUS, FEC_INI, FEC_FIN, MOT_AUS)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?)", siguienteId(cn, Modulo.AUSENCIA), persona,
                        operador, tipo, desde.toString(), hasta.toString(), motivo);
            } else {
                aplicar(cn, "UPDATE AUSENCIA SET IDE_PER=?, TIP_AUS=?, FEC_INI=?, FEC_FIN=?, MOT_AUS=? WHERE IDE_AUS=?",
                        persona, tipo, desde.toString(), hasta.toString(), motivo, id);
            }
        });
    }

    void guardarProgramacion(String id, String persona, String tipo, LocalDate fecha, String observacion)
            throws SQLException, NegocioException {
        obligatorio(persona, "personal");
        if (fecha == null) {
            throw new NegocioException("Selecciona la fecha de programación.");
        }
        escribir(cn -> {
            if (id == null) {
                aplicar(cn, "INSERT INTO PROGRAMACION (IDE_PRO, IDE_PER, IDE_USU, FEC_PRO, TIP_PRO, OBS_PRO)"
                        + " VALUES (?, ?, ?, ?, ?, ?)", siguienteId(cn, Modulo.PROGRAMACION), persona,
                        operador, fecha.toString(), tipo, observacion);
            } else {
                aplicar(cn, "UPDATE PROGRAMACION SET IDE_PER=?, FEC_PRO=?, TIP_PRO=?, OBS_PRO=? WHERE IDE_PRO=?",
                        persona, fecha.toString(), tipo, observacion, id);
            }
        });
    }

    void eliminar(Modulo modulo, String id) throws SQLException, NegocioException {
        if (modulo != Modulo.AUSENCIA && modulo != Modulo.PROGRAMACION) {
            throw new IllegalArgumentException("El módulo no admite eliminación.");
        }
        escribir(cn -> aplicar(cn, "DELETE FROM " + modulo.name() + " WHERE " + modulo.columnaId + "=?", id));
    }

    void alternarEstado(Modulo modulo, String id) throws SQLException, NegocioException {
        if (modulo == Modulo.PERSONAL) {
            escribir(cn -> aplicar(cn, "UPDATE PERSONAL SET IDE_EST = CASE IDE_EST WHEN 'ACT' THEN 'INA'"
                    + " ELSE 'ACT' END WHERE IDE_PER=?", id));
        } else if (modulo == Modulo.USUARIO) {
            if (operador != null && operador.equals(id)) {
                throw new NegocioException("La cuenta de tu sesión debe permanecer activa.");
            }
            escribir(cn -> aplicar(cn, "UPDATE USUARIO SET ACT_USU = 1 - ACT_USU WHERE IDE_USU=?", id));
        } else {
            throw new IllegalArgumentException("El módulo no admite cambios de estado.");
        }
    }

    void crearUsuario(String login, String nombre, String apellido, String rol, char[] clave)
            throws SQLException, NegocioException {
        if (!login.matches("[A-Za-z0-9._-]{3,40}")) {
            throw new NegocioException("El usuario debe tener de 3 a 40 letras ASCII, dígitos, puntos, guiones o guiones bajos.");
        }
        obligatorio(nombre, "nombres");
        obligatorio(apellido, "apellidos");
        obligatorio(rol, "rol");
        String hash = nuevaClave(clave);
        escribir(cn -> {
            try (PreparedStatement ps = cn.prepareStatement("SELECT 1 FROM USUARIO WHERE LOG_USU = ? COLLATE NOCASE")) {
                ps.setString(1, login);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        throw new NegocioException("Ese nombre de usuario ya existe.");
                    }
                }
            }
            aplicar(cn, "INSERT INTO USUARIO (IDE_USU, IDE_ROL, NOM_USU, APE_USU, LOG_USU, PAS_USU)"
                    + " VALUES (?, ?, ?, ?, ?, ?)", siguienteId(cn, Modulo.USUARIO), rol, nombre, apellido, login, hash);
        });
    }

    void cambiarClave(String id, char[] clave) throws SQLException, NegocioException {
        String hash = nuevaClave(clave);
        escribir(cn -> aplicar(cn, "UPDATE USUARIO SET PAS_USU=? WHERE IDE_USU=?", hash, id));
    }

    void cambiarRol(String id, String rol) throws SQLException, NegocioException {
        obligatorio(rol, "rol");
        if (operador != null && operador.equals(id) && !"ROL001".equals(rol)) {
            throw new NegocioException("Tu cuenta debe conservar el rol de administrador durante la sesión.");
        }
        escribir(cn -> aplicar(cn, "UPDATE USUARIO SET IDE_ROL=? WHERE IDE_USU=?", rol, id));
    }

    private static String nuevaClave(char[] clave) throws NegocioException {
        if (clave.length < 8 || clave.length > 128) {
            throw new NegocioException("La clave debe tener de 8 a 128 caracteres.");
        }
        return Claves.proteger(clave);
    }

    private static void obligatorio(String valor, String campo) throws NegocioException {
        if (valor == null || valor.trim().isEmpty()) {
            throw new NegocioException("Completa el campo " + campo + ".");
        }
    }

    @FunctionalInterface
    private interface Escritura {
        void ejecutar(Connection cn) throws SQLException, NegocioException;
    }

    private void escribir(Escritura accion) throws SQLException, NegocioException {
        try (Connection cn = Conexion.getConecta(); Statement tx = cn.createStatement()) {
            tx.execute("BEGIN IMMEDIATE");
            try {
                exigirAdmin(cn);
                accion.ejecutar(cn);
                tx.execute("COMMIT");
            } catch (SQLException | NegocioException | RuntimeException ex) {
                try {
                    tx.execute("ROLLBACK");
                } catch (SQLException rollback) {
                    ex.addSuppressed(rollback);
                }
                throw ex;
            }
        }
    }

    private void exigirAdmin(Connection cn) throws SQLException, NegocioException {
        try (PreparedStatement ps = cn.prepareStatement(
                "SELECT 1 FROM USUARIO WHERE IDE_USU = ? AND IDE_ROL = 'ROL001' AND ACT_USU = 1")) {
            ps.setString(1, operador);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new NegocioException("Esta operación requiere una cuenta de administrador activa.");
                }
            }
        }
    }

    private static void aplicar(Connection cn, String sql, Object... valores) throws SQLException, NegocioException {
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            for (int i = 0; i < valores.length; i++) {
                ps.setObject(i + 1, valores[i]);
            }
            if (ps.executeUpdate() != 1) {
                throw new NegocioException("El registro ya no existe.");
            }
        }
    }

    private static String siguienteId(Connection cn, Modulo modulo) throws SQLException {
        String sql = "SELECT COALESCE(MAX(CAST(SUBSTR(" + modulo.columnaId + ", 4) AS INTEGER)), 0) + 1 FROM "
                + modulo.name() + " WHERE " + modulo.columnaId + " GLOB ?";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, modulo.prefijo + "[0-9]*");
            try (ResultSet rs = ps.executeQuery()) {
                int digitos = modulo == Modulo.AUSENCIA || modulo == Modulo.PROGRAMACION ? 5 : 3;
                return String.format(java.util.Locale.ROOT, "%s%0" + digitos + "d", modulo.prefijo, rs.getLong(1));
            }
        }
    }
}
