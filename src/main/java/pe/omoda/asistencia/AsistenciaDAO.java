package pe.omoda.asistencia;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reemplaza a los procedimientos almacenados de SQL Server (SQLite no tiene procedimientos).
 * Cada metodo equivale a un SP: validarLogin = SP_VALIDARLOGIN, detalle = FN_ASISTENCIADIA y SP_REPORTESEMANAL,
 * registrarAsistencia = SP_REGISTRARASISTENCIA, etc.
 */
public class AsistenciaDAO {

    private static final DateTimeFormatter MOMENTO = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // Equivale a dbo.FN_ASISTENCIADIA aplicada a un rango de fechas (una fila por persona y por dia)
    // Parametros: 1 = desde, 2 = hasta, 3 = momento actual (para decidir PENDIENTE o FALTA)
    private static final String SQL_DETALLE =
            "WITH RECURSIVE d(fecha) AS (\n" +
            "    SELECT ?\n" +
            "    UNION ALL\n" +
            "    SELECT date(fecha, '+1 day') FROM d WHERE fecha < ?\n" +
            "),\n" +
            "base AS (\n" +
            "    SELECT d.fecha AS FECHA,\n" +
            "           P.IDE_PER AS CODIGO,\n" +
            "           P.NOM_PER || ' ' || P.APE_PER AS PERSONAL,\n" +
            "           A.NOM_ARE AS AREA,\n" +
            "           T.NOM_TUR AS TURNO,\n" +
            "           T.HOR_ENT AS HORA_PROGRAMADA,\n" +
            "           P.TIP_PER, P.DIA_DES, P.IDE_EST,\n" +
            "           ((CAST(strftime('%w', d.fecha) AS INTEGER) + 6) % 7) + 1 AS DIA_SEM,\n" +
            "           (SELECT MIN(X.FEC_ASI || ' ' || X.HOR_ASI) FROM ASISTENCIA X\n" +
            "             WHERE X.IDE_PER = P.IDE_PER AND X.FEC_JOR = d.fecha AND X.TIP_ASI = 'INGRESO') AS ING,\n" +
            "           (SELECT MAX(X.FEC_ASI || ' ' || X.HOR_ASI) FROM ASISTENCIA X\n" +
            "             WHERE X.IDE_PER = P.IDE_PER AND X.FEC_JOR = d.fecha AND X.TIP_ASI = 'SALIDA') AS SAL,\n" +
            "           (SELECT U.TIP_AUS FROM AUSENCIA U\n" +
            "             WHERE U.IDE_PER = P.IDE_PER AND d.fecha BETWEEN U.FEC_INI AND U.FEC_FIN\n" +
            "             ORDER BY U.FEC_INI LIMIT 1) AS AUS,\n" +
            "           (SELECT G.TIP_PRO FROM PROGRAMACION G\n" +
            "             WHERE G.IDE_PER = P.IDE_PER AND G.FEC_PRO = d.fecha) AS PRO\n" +
            "      FROM d\n" +
            "     CROSS JOIN PERSONAL P\n" +
            "      JOIN AREA A ON P.IDE_ARE = A.IDE_ARE\n" +
            "      JOIN TURNO T ON P.IDE_TUR = T.IDE_TUR\n" +
            "),\n" +
            "calc AS (\n" +
            "    SELECT base.*,\n" +
            "           CASE WHEN PRO IS NOT NULL THEN 1\n" +
            "                WHEN TIP_PER = 'RELEVO' THEN 0\n" +
            "                WHEN DIA_DES = DIA_SEM THEN 0\n" +
            "                ELSE 1 END AS ESP,\n" +
            "           CASE WHEN ING IS NOT NULL THEN\n" +
            "                     CASE WHEN ING > FECHA || ' ' || HORA_PROGRAMADA THEN 'TARDANZA' ELSE 'PUNTUAL' END\n" +
            "                WHEN SAL IS NOT NULL THEN 'SALIDA SIN INGRESO'\n" +
            "                WHEN AUS IS NOT NULL THEN AUS\n" +
            "                WHEN FECHA || ' ' || HORA_PROGRAMADA > ? THEN 'PENDIENTE'\n" +
            "                ELSE 'FALTA' END AS SITUACION\n" +
            "      FROM base\n" +
            ")\n" +
            "SELECT FECHA, CODIGO, PERSONAL, AREA, TURNO, HORA_PROGRAMADA,\n" +
            "       substr(ING, 12, 8) AS HORA_INGRESO,\n" +
            "       substr(SAL, 12, 8) AS HORA_SALIDA,\n" +
            "       SITUACION,\n" +
            "       CASE WHEN SITUACION IN ('PUNTUAL','TARDANZA','DESCANSO','PERMISO','VACACIONES','SALUD','ACCIDENTE') THEN 'SI'\n" +
            "            WHEN SITUACION = 'PENDIENTE' THEN '-'\n" +
            "            ELSE 'NO' END AS COMPUTA,\n" +
            "       CASE WHEN ESP = 0 AND ING IS NOT NULL THEN 'TRABAJO NO PROGRAMADO'\n" +
            "            WHEN ING IS NOT NULL AND SAL IS NULL THEN 'SIN SALIDA REGISTRADA'\n" +
            "            WHEN PRO = 'RELEVO' THEN 'RELEVO'\n" +
            "            WHEN PRO = 'DOMINGO' THEN 'DOMINGO PROGRAMADO'\n" +
            "            ELSE '' END AS OBSERVACION\n" +
            "  FROM calc\n" +
            " WHERE (IDE_EST = 'ACT' AND ESP = 1) OR ING IS NOT NULL OR SAL IS NOT NULL\n" +
            " ORDER BY FECHA, AREA, PERSONAL\n";

    // ---------------------------------------------------------------- SP_VALIDARLOGIN
    /** Devuelve {codigo, usuario, codRol, rol} o null si el usuario o la clave no coinciden. */
    public String[] validarLogin(String login, String clave) throws SQLException {
        char[] caracteres = clave.toCharArray();
        try {
            return validarLogin(login, caracteres);
        } finally {
            java.util.Arrays.fill(caracteres, '\0');
        }
    }

    public String[] validarLogin(String login, char[] clave) throws SQLException {
        String sql = "SELECT U.IDE_USU, U.NOM_USU || ' ' || U.APE_USU, R.IDE_ROL, R.NOM_ROL, U.PAS_USU "
                + "FROM USUARIO U JOIN ROL R ON U.IDE_ROL = R.IDE_ROL "
                + "WHERE U.LOG_USU = ? COLLATE NOCASE AND U.ACT_USU = 1";
        try (Connection cn = Conexion.getConecta(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, login);
            String[] datos;
            String almacenada;
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                datos = new String[]{rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4)};
                almacenada = rs.getString(5);
            }
            if (!Claves.coincide(clave, almacenada)) {
                return null;
            }
            String hash = Claves.heredada(almacenada) ? Claves.proteger(clave) : almacenada;
            if (!hash.equals(almacenada)) {
                try (PreparedStatement cambio = cn.prepareStatement(
                        "UPDATE USUARIO SET PAS_USU = ? WHERE IDE_USU = ? AND PAS_USU = ? AND ACT_USU = 1")) {
                    cambio.setString(1, hash);
                    cambio.setString(2, datos[0]);
                    cambio.setString(3, almacenada);
                    if (cambio.executeUpdate() != 1) {
                        return null;
                    }
                }
            }
            try (PreparedStatement activa = cn.prepareStatement("SELECT 1 FROM USUARIO "
                    + "WHERE IDE_USU = ? AND IDE_ROL = ? AND PAS_USU = ? AND ACT_USU = 1")) {
                activa.setString(1, datos[0]);
                activa.setString(2, datos[2]);
                activa.setString(3, hash);
                try (ResultSet rs = activa.executeQuery()) {
                    return rs.next() ? datos : null;
                }
            }
        }
    }

    // ---------------------------------------------------------------- SP_REPORTEASISTENCIADIA / detalle semanal
    public List<FilaReporte> detalle(LocalDate desde, LocalDate hasta) throws SQLException {
        if (hasta.isBefore(desde) || ChronoUnit.DAYS.between(desde, hasta) > 366) {
            throw new SQLException("RANGO DE FECHAS INVALIDO (MAXIMO 367 DIAS)");
        }
        List<FilaReporte> lista = new ArrayList<>();
        try (Connection cn = Conexion.getConecta(); PreparedStatement ps = cn.prepareStatement(SQL_DETALLE)) {
            ps.setString(1, desde.toString());
            ps.setString(2, hasta.toString());
            ps.setString(3, LocalDateTime.now().format(MOMENTO));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new FilaReporte(nz(rs.getString(1)), nz(rs.getString(2)), nz(rs.getString(3)),
                            nz(rs.getString(4)), nz(rs.getString(5)), nz(rs.getString(6)), nz(rs.getString(7)),
                            nz(rs.getString(8)), nz(rs.getString(9)), nz(rs.getString(10)), nz(rs.getString(11))));
                }
            }
        }
        return lista;
    }

    // ---------------------------------------------------------------- resumen por persona de SP_REPORTESEMANAL
    public List<ResumenPersona> resumen(List<FilaReporte> filas) {
        Map<String, int[]> cuenta = new LinkedHashMap<>();
        Map<String, String[]> datos = new LinkedHashMap<>();
        for (FilaReporte f : filas) {
            int[] c = cuenta.computeIfAbsent(f.codigo(), k -> new int[6]);
            datos.putIfAbsent(f.codigo(), new String[]{f.personal(), f.area()});
            switch (f.situacion()) {
                case "PUNTUAL":
                    c[0]++;
                    break;
                case "TARDANZA":
                    c[1]++;
                    break;
                case "DESCANSO":
                case "PERMISO":
                case "VACACIONES":
                case "SALUD":
                case "ACCIDENTE":
                    c[2]++;
                    break;
                case "FALTA":
                case "SALIDA SIN INGRESO":
                    c[3]++;
                    break;
                default:
                    break;
            }
            if ("SIN SALIDA REGISTRADA".equals(f.observacion())) {
                c[4]++;
            }
            if ("SI".equals(f.computa())) {
                c[5]++;
            }
        }
        List<ResumenPersona> lista = new ArrayList<>();
        for (Map.Entry<String, int[]> e : cuenta.entrySet()) {
            int[] c = e.getValue();
            String[] d = datos.get(e.getKey());
            lista.add(new ResumenPersona(e.getKey(), d[0], d[1], c[0], c[1], c[2], c[3], c[4], c[5]));
        }
        lista.sort(Comparator.comparing(ResumenPersona::area).thenComparing(ResumenPersona::personal));
        return lista;
    }

    // ---------------------------------------------------------------- consultas de listas
    public Tabla listarPersonal() throws SQLException {
        return consultar("SELECT P.IDE_PER AS CODIGO, P.DNI_PER AS DNI, P.NOM_PER || ' ' || P.APE_PER AS PERSONAL, "
                + "A.NOM_ARE AS AREA, T.NOM_TUR AS TURNO, T.HOR_ENT AS \"HORA ENTRADA\", T.HOR_SAL AS \"HORA SALIDA\", "
                + "P.TIP_PER AS TIPO, "
                + "CASE P.DIA_DES WHEN 1 THEN 'LUNES' WHEN 2 THEN 'MARTES' WHEN 3 THEN 'MIERCOLES' WHEN 4 THEN 'JUEVES' "
                + "WHEN 5 THEN 'VIERNES' WHEN 6 THEN 'SABADO' WHEN 7 THEN 'DOMINGO' ELSE 'SEGUN PROGRAMACION' END AS \"DESCANSO SEMANAL\", "
                + "CASE WHEN P.PLA_ROS IS NULL THEN 'NO' ELSE 'SI' END AS \"ROSTRO REGISTRADO\", "
                + "CASE WHEN P.PLA_HUE IS NULL THEN 'NO' ELSE 'SI' END AS \"HUELLA REGISTRADA\", "
                + "E.NOM_EST AS ESTADO "
                + "FROM PERSONAL P JOIN AREA A ON P.IDE_ARE = A.IDE_ARE JOIN TURNO T ON P.IDE_TUR = T.IDE_TUR "
                + "JOIN ESTADO E ON P.IDE_EST = E.IDE_EST ORDER BY A.NOM_ARE, P.APE_PER");
    }

    public Tabla listarAusencias() throws SQLException {
        return consultar("SELECT X.IDE_AUS AS \"COD AUSENCIA\", P.NOM_PER || ' ' || P.APE_PER AS PERSONAL, X.TIP_AUS AS TIPO, "
                + "X.FEC_INI AS DESDE, X.FEC_FIN AS HASTA, CAST(julianday(X.FEC_FIN) - julianday(X.FEC_INI) AS INTEGER) + 1 AS \"DIAS CALENDARIO\", "
                + "U.NOM_USU || ' ' || U.APE_USU AS \"REGISTRADO POR\", X.MOT_AUS AS MOTIVO "
                + "FROM AUSENCIA X JOIN PERSONAL P ON X.IDE_PER = P.IDE_PER JOIN USUARIO U ON X.IDE_USU = U.IDE_USU "
                + "ORDER BY X.FEC_INI");
    }

    public Tabla listarProgramacion() throws SQLException {
        return consultar("SELECT G.IDE_PRO AS \"COD PROGRAMACION\", G.FEC_PRO AS FECHA, "
                + "CASE ((CAST(strftime('%w', G.FEC_PRO) AS INTEGER) + 6) % 7) + 1 WHEN 1 THEN 'LUNES' WHEN 2 THEN 'MARTES' "
                + "WHEN 3 THEN 'MIERCOLES' WHEN 4 THEN 'JUEVES' WHEN 5 THEN 'VIERNES' WHEN 6 THEN 'SABADO' ELSE 'DOMINGO' END AS DIA, "
                + "P.IDE_PER AS CODIGO, P.NOM_PER || ' ' || P.APE_PER AS PERSONAL, A.NOM_ARE AS AREA, G.TIP_PRO AS TIPO, "
                + "G.OBS_PRO AS OBSERVACION "
                + "FROM PROGRAMACION G JOIN PERSONAL P ON G.IDE_PER = P.IDE_PER JOIN AREA A ON P.IDE_ARE = A.IDE_ARE "
                + "ORDER BY G.FEC_PRO DESC, A.NOM_ARE, P.APE_PER");
    }

    /** Personal activo para llenar el combo: {codigo, nombre completo}. */
    public List<String[]> personalActivo() throws SQLException {
        List<String[]> lista = new ArrayList<>();
        try (Connection cn = Conexion.getConecta(); Statement st = cn.createStatement();
             ResultSet rs = st.executeQuery("SELECT IDE_PER, NOM_PER || ' ' || APE_PER FROM PERSONAL "
                     + "WHERE IDE_EST = 'ACT' ORDER BY APE_PER")) {
            while (rs.next()) {
                lista.add(new String[]{rs.getString(1), rs.getString(2)});
            }
        }
        return lista;
    }

    private Tabla consultar(String sql, Object... parametros) throws SQLException {
        try (Connection cn = Conexion.getConecta(); PreparedStatement ps = cn.prepareStatement(sql)) {
            for (int i = 0; i < parametros.length; i++) {
                ps.setObject(i + 1, parametros[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                ResultSetMetaData md = rs.getMetaData();
                int n = md.getColumnCount();
                String[] columnas = new String[n];
                for (int i = 0; i < n; i++) {
                    columnas[i] = md.getColumnLabel(i + 1);
                }
                List<Object[]> filas = new ArrayList<>();
                while (rs.next()) {
                    Object[] fila = new Object[n];
                    for (int i = 0; i < n; i++) {
                        Object v = rs.getObject(i + 1);
                        fila[i] = (v == null) ? "" : v;
                    }
                    filas.add(fila);
                }
                return new Tabla(columnas, filas);
            }
        }
    }

    // ---------------------------------------------------------------- SP_REGISTRARASISTENCIA
    /**
     * FACIAL / HUELLA: usan la fecha y hora del sistema (fec y hor deben venir null).
     * MANUAL: solo el administrador; lleva fecha, hora de la tablilla y el motivo en obs.
     */
    public String registrarAsistencia(String per, String usu, String tip, String met, String obs,
                                      LocalDate fec, LocalTime hor) throws SQLException, NegocioException {
        return guardarMarcacion(per, usu, tip, met, obs, fec, hor, false);
    }

    String simularAsistencia(String per, String usu, String tip, String met) throws SQLException, NegocioException {
        if (!"FACIAL".equals(met) && !"HUELLA".equals(met)) {
            throw new NegocioException("Selecciona un método biométrico para la simulación.");
        }
        return guardarMarcacion(per, usu, tip, met, "SIMULACIÓN SIN LECTOR", null, null, true);
    }

    private String guardarMarcacion(String per, String usu, String tip, String met, String obs,
                                   LocalDate fec, LocalTime hor, boolean simulacion) throws SQLException, NegocioException {
        if (obs == null || obs.trim().isEmpty()) {
            obs = "REGISTRO AUTOMATICO";
        }
        try (Connection cn = Conexion.getConecta(); Statement st = cn.createStatement()) {
            st.execute("BEGIN IMMEDIATE");          // bloquea la escritura para generar el codigo sin choques
            boolean correcto = false;
            try {
                String mensaje = registrar(cn, per, usu, tip, met, obs, fec, hor, simulacion);
                st.execute("COMMIT");
                correcto = true;
                return mensaje;
            } finally {
                if (!correcto) {
                    try {
                        st.execute("ROLLBACK");
                    } catch (SQLException ignorado) {
                        // la transaccion ya se cerro
                    }
                }
            }
        }
    }

    private String registrar(Connection cn, String per, String usu, String tip, String met, String obs,
                             LocalDate fec, LocalTime hor, boolean simulacion) throws SQLException, NegocioException {
        // Datos del personal y de su turno
        String ent = null, sal = null, ros = null, hue = null;
        try (PreparedStatement ps = cn.prepareStatement("SELECT T.HOR_ENT, T.HOR_SAL, P.PLA_ROS, P.PLA_HUE "
                + "FROM PERSONAL P JOIN TURNO T ON P.IDE_TUR = T.IDE_TUR WHERE P.IDE_PER = ? AND P.IDE_EST = 'ACT'")) {
            ps.setString(1, per);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    ent = rs.getString(1);
                    sal = rs.getString(2);
                    ros = rs.getString(3);
                    hue = rs.getString(4);
                }
            }
        }
        if (ent == null) {
            throw new NegocioException("EL PERSONAL NO EXISTE O ESTA INACTIVO");
        }

        String rolUsuario = null;
        try (PreparedStatement ps = cn.prepareStatement("SELECT IDE_ROL FROM USUARIO WHERE IDE_USU = ? AND ACT_USU = 1")) {
            ps.setString(1, usu);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    rolUsuario = rs.getString(1);
                }
            }
        }
        if (rolUsuario == null) {
            throw new NegocioException("EL USUARIO NO EXISTE O ESTÁ INACTIVO");
        }
        if (!tip.equals("INGRESO") && !tip.equals("SALIDA")) {
            throw new NegocioException("EL TIPO DE REGISTRO DEBE SER INGRESO O SALIDA");
        }
        if (!met.equals("FACIAL") && !met.equals("HUELLA") && !met.equals("MANUAL")) {
            throw new NegocioException("EL METODO DEBE SER FACIAL, HUELLA O MANUAL");
        }

        if (met.equals("MANUAL")) {
            if (!"ROL001".equals(rolUsuario)) {
                throw new NegocioException("SOLO EL ADMINISTRADOR PUEDE HACER UN REGISTRO MANUAL");
            }
            if (fec == null || hor == null) {
                throw new NegocioException("EL REGISTRO MANUAL DEBE LLEVAR LA FECHA Y HORA DE LA TABLILLA");
            }
            if (obs.equals("REGISTRO AUTOMATICO")) {
                throw new NegocioException("EL REGISTRO MANUAL DEBE LLEVAR EL MOTIVO EN LA OBSERVACION");
            }
            if (LocalDateTime.of(fec, hor).isAfter(LocalDateTime.now())) {
                throw new NegocioException("NO SE PUEDE REGISTRAR UNA FECHA Y HORA FUTURA");
            }
        } else {
            if (fec != null || hor != null) {
                throw new NegocioException("SOLO EL REGISTRO MANUAL PUEDE LLEVAR FECHA Y HORA PROPIAS");
            }
            if (!simulacion && ((met.equals("FACIAL") && ros == null) || (met.equals("HUELLA") && hue == null))) {
                throw new NegocioException("EL PERSONAL NO TIENE REGISTRADO ESE DATO BIOMETRICO");
            }
            LocalDateTime ahora = LocalDateTime.now().withNano(0);
            fec = ahora.toLocalDate();
            hor = ahora.toLocalTime();
        }
        hor = hor.withNano(0);

        // Jornada: en un turno que cruza la medianoche, lo registrado antes del mediodia es de la jornada anterior
        LocalDate jor = fec;
        if (sal.compareTo(ent) < 0 && hor.isBefore(LocalTime.NOON)) {
            jor = fec.minusDays(1);
        }

        // Ultimo registro de esa persona en la misma jornada
        String ultimo = null;
        LocalDateTime ultimoMomento = null;
        try (PreparedStatement ps = cn.prepareStatement("SELECT TIP_ASI, FEC_ASI, HOR_ASI FROM ASISTENCIA "
                + "WHERE IDE_PER = ? AND FEC_JOR = ? ORDER BY FEC_ASI DESC, HOR_ASI DESC LIMIT 1")) {
            ps.setString(1, per);
            ps.setString(2, jor.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    ultimo = rs.getString(1);
                    ultimoMomento = LocalDateTime.of(LocalDate.parse(rs.getString(2)), LocalTime.parse(rs.getString(3)));
                }
            }
        }
        if (ultimoMomento != null && !LocalDateTime.of(fec, hor).isAfter(ultimoMomento)) {
            throw new NegocioException("EL REGISTRO DEBE SER POSTERIOR AL ULTIMO REGISTRO DE LA JORNADA");
        }
        if (tip.equals(ultimo)) {
            throw new NegocioException("YA EXISTE UN REGISTRO DE ESE TIPO COMO ULTIMO MOVIMIENTO DE LA JORNADA");
        }
        if (tip.equals("SALIDA") && ultimo == null) {
            throw new NegocioException("NO SE PUEDE REGISTRAR UNA SALIDA SIN UN INGRESO PREVIO EN LA JORNADA");
        }

        // Nuevo codigo ASI0000001, ASI0000002, ...
        int n = 1;
        try (Statement st = cn.createStatement();
             ResultSet rs = st.executeQuery("SELECT IFNULL(MAX(CAST(SUBSTR(IDE_ASI, 4, 7) AS INTEGER)), 0) + 1 FROM ASISTENCIA")) {
            if (rs.next()) {
                n = rs.getInt(1);
            }
        }
        String id = String.format("ASI%07d", n);

        try (PreparedStatement ps = cn.prepareStatement("INSERT INTO ASISTENCIA VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
            ps.setString(1, id);
            ps.setString(2, per);
            ps.setString(3, usu);
            ps.setString(4, tip);
            ps.setString(5, jor.toString());
            ps.setString(6, fec.toString());
            ps.setString(7, hor.toString().length() == 5 ? hor + ":00" : hor.toString());
            ps.setString(8, met);
            ps.setString(9, obs);
            ps.executeUpdate();
        }
        return "ASISTENCIA REGISTRADA: " + id + " (jornada " + jor + ")";
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
