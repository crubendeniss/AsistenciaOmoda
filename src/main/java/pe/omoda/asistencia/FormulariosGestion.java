package pe.omoda.asistencia;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.text.ParseException;
import java.time.LocalDate;
import java.util.Arrays;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import pe.omoda.asistencia.GestionDAO.Catalogo;
import pe.omoda.asistencia.GestionDAO.Modulo;
import pe.omoda.asistencia.GestionDAO.Opcion;

final class FormulariosGestion {
    private static final String[] AUSENCIAS = {"DESCANSO", "PERMISO", "VACACIONES", "SALUD", "ACCIDENTE"};
    private final GestionDAO dao;

    FormulariosGestion(GestionDAO dao) {
        this.dao = dao;
    }

    void configurar(PnlTabla personal, PnlTabla ausencias, PnlTabla programacion, PnlTabla usuarios) {
        personal.agregarAccion("Dar de alta", false, id -> abrir(personal, () -> personal(personal, id)));
        personal.agregarAccion("Editar", true, id -> abrir(personal, () -> personal(personal, id)));
        personal.agregarAccion("Activar / Desactivar", true, id -> estado(personal, Modulo.PERSONAL, id));
        ausencias.agregarAccion("Crear", false, id -> abrir(ausencias, () -> ausencia(ausencias, id)));
        ausencias.agregarAccion("Modificar", true, id -> abrir(ausencias, () -> ausencia(ausencias, id)));
        ausencias.agregarAccion("Anular", true, id -> eliminar(ausencias, Modulo.AUSENCIA, id));
        programacion.agregarAccion("Crear", false, id -> abrir(programacion, () -> programacion(programacion, id)));
        programacion.agregarAccion("Modificar", true, id -> abrir(programacion, () -> programacion(programacion, id)));
        programacion.agregarAccion("Eliminar", true, id -> eliminar(programacion, Modulo.PROGRAMACION, id));
        usuarios.agregarAccion("Crear usuario", false, id -> abrir(usuarios, () -> usuario(usuarios)));
        usuarios.agregarAccion("Cambiar clave", true, id -> clave(usuarios, id));
        usuarios.agregarAccion("Cambiar rol", true, id -> abrir(usuarios, () -> rol(usuarios, id)));
        usuarios.agregarAccion("Activar / Desactivar", true, id -> estado(usuarios, Modulo.USUARIO, id));
    }

    private void personal(PnlTabla tabla, String id) throws SQLException, NegocioException {
        String[] valores = valores(Modulo.PERSONAL, id, 7);
        JTextField dni = campo(valores[0]);
        JTextField nombres = campo(valores[1]);
        JTextField apellidos = campo(valores[2]);
        JComboBox<Opcion> area = catalogo(Catalogo.AREAS, valores[3]);
        JComboBox<Opcion> turno = catalogo(Catalogo.TURNOS, valores[4]);
        JComboBox<String> tipo = lista(valores[5], "TITULAR", "RELEVO");
        JComboBox<String> descanso = new JComboBox<>(new String[]{"Según programación", "Lunes", "Martes",
            "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"});
        if (valores[6] != null) {
            descanso.setSelectedIndex(Integer.parseInt(valores[6]));
        }
        JPanel formulario = formulario(new String[]{"DNI", "Nombres", "Apellidos", "Área", "Turno", "Tipo",
            "Descanso semanal"}, dni, nombres, apellidos, area, turno, tipo, descanso);
        guardar(tabla, id == null ? "Dar de alta personal" : "Editar personal · " + id, formulario,
                () -> dao.guardarPersonal(id, texto(dni), texto(nombres), texto(apellidos), codigo(area),
                        codigo(turno), (String) tipo.getSelectedItem(),
                        descanso.getSelectedIndex() == 0 ? null : String.valueOf(descanso.getSelectedIndex())));
    }

    private void ausencia(PnlTabla tabla, String id) throws SQLException, NegocioException {
        String[] valores = valores(Modulo.AUSENCIA, id, 5);
        JComboBox<Opcion> persona = catalogo(Catalogo.PERSONAS, valores[0]);
        JComboBox<String> tipo = lista(valores[1], AUSENCIAS);
        JSpinner desde = fecha(valores[2]);
        JSpinner hasta = fecha(valores[3]);
        JTextField motivo = campo(valores[4]);
        guardar(tabla, id == null ? "Crear ausencia" : "Modificar ausencia · " + id,
                formulario(new String[]{"Personal", "Tipo", "Desde", "Hasta", "Motivo"},
                        persona, tipo, desde, hasta, motivo),
                () -> dao.guardarAusencia(id, codigo(persona), (String) tipo.getSelectedItem(),
                        Estilo.fecha(desde), Estilo.fecha(hasta), texto(motivo)));
    }

    private void programacion(PnlTabla tabla, String id) throws SQLException, NegocioException {
        String[] valores = valores(Modulo.PROGRAMACION, id, 4);
        JComboBox<Opcion> persona = catalogo(Catalogo.PERSONAS, valores[0]);
        JComboBox<String> tipo = lista(valores[1], "DOMINGO", "RELEVO");
        JSpinner fecha = fecha(valores[2]);
        JTextField nota = campo(valores[3]);
        guardar(tabla, id == null ? "Crear programación" : "Modificar programación · " + id,
                formulario(new String[]{"Personal", "Tipo", "Fecha", "Observación"},
                        persona, tipo, fecha, nota),
                () -> dao.guardarProgramacion(id, codigo(persona), (String) tipo.getSelectedItem(),
                        Estilo.fecha(fecha), texto(nota)));
    }

    private void usuario(PnlTabla tabla) throws SQLException {
        JTextField login = campo(null);
        JTextField nombre = campo(null);
        JTextField apellido = campo(null);
        JComboBox<Opcion> rol = catalogo(Catalogo.ROLES, "ROL002");
        JPasswordField clave = new JPasswordField(20);
        try {
            guardar(tabla, "Crear usuario", formulario(new String[]{"Usuario", "Nombres", "Apellidos", "Rol", "Clave"},
                    login, nombre, apellido, rol, clave), () -> {
                char[] caracteres = clave.getPassword();
                try {
                    dao.crearUsuario(texto(login), texto(nombre), texto(apellido), codigo(rol), caracteres);
                } finally {
                    Arrays.fill(caracteres, '\0');
                    clave.setText("");
                }
            });
        } finally {
            clave.setText("");
        }
    }

    private void clave(PnlTabla tabla, String id) {
        JPasswordField clave = new JPasswordField(20);
        try {
            guardar(tabla, "Cambiar clave · " + id, formulario(new String[]{"Nueva clave"}, clave), () -> {
                char[] caracteres = clave.getPassword();
                try {
                    dao.cambiarClave(id, caracteres);
                } finally {
                    Arrays.fill(caracteres, '\0');
                    clave.setText("");
                }
            });
        } finally {
            clave.setText("");
        }
    }

    private void rol(PnlTabla tabla, String id) throws SQLException, NegocioException {
        JComboBox<Opcion> rol = catalogo(Catalogo.ROLES, dao.editar(Modulo.USUARIO, id)[0]);
        guardar(tabla, "Cambiar rol · " + id, formulario(new String[]{"Rol"}, rol),
                () -> dao.cambiarRol(id, codigo(rol)));
    }

    private void eliminar(PnlTabla tabla, Modulo modulo, String id) {
        String mensaje = modulo == Modulo.AUSENCIA
                ? "¿Anular definitivamente la ausencia " + id + "?" : "¿Eliminar la programación " + id + "?";
        confirmar(tabla, mensaje, () -> dao.eliminar(modulo, id));
    }

    private void estado(PnlTabla tabla, Modulo modulo, String id) {
        confirmar(tabla, "¿Cambiar el estado de " + id + "?", () -> dao.alternarEstado(modulo, id));
    }

    private void confirmar(PnlTabla tabla, String mensaje, Accion accion) {
        if (JOptionPane.showConfirmDialog(tabla, mensaje, "Confirmar cambio",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION) {
            abrir(tabla, () -> {
                accion.ejecutar();
                tabla.refrescar();
            });
        }
    }

    private void guardar(PnlTabla tabla, String titulo, JPanel formulario, Accion accion) {
        Object[] opciones = {"Guardar", "Cancelar"};
        while (JOptionPane.showOptionDialog(tabla, formulario, titulo, JOptionPane.YES_NO_OPTION,
                JOptionPane.PLAIN_MESSAGE, null, opciones, opciones[0]) == JOptionPane.YES_OPTION) {
            if (abrir(tabla, accion)) {
                tabla.refrescar();
                return;
            }
        }
    }

    private boolean abrir(PnlTabla tabla, Accion accion) {
        try {
            accion.ejecutar();
            return true;
        } catch (NegocioException ex) {
            Estilo.aviso(tabla, ex.getMessage());
        } catch (ParseException ex) {
            Estilo.aviso(tabla, "Ingresa una fecha válida en formato DD/MM/AAAA.");
        } catch (SQLException ex) {
            String error = ex.getMessage();
            if (error.contains("PERSONAL.DNI_PER")) {
                Estilo.aviso(tabla, "Ya existe una persona con ese DNI.");
            } else if (error.contains("USUARIO.LOG_USU") || error.contains("UX_USUARIO_LOGIN")) {
                Estilo.aviso(tabla, "Ese nombre de usuario ya existe.");
            } else if (error.contains("PROGRAMACION.IDE_PER, PROGRAMACION.FEC_PRO")) {
                Estilo.aviso(tabla, "Ya existe una programación para esa persona y fecha.");
            } else {
                Estilo.error(tabla, error);
            }
        }
        return false;
    }

    private String[] valores(Modulo modulo, String id, int campos) throws SQLException, NegocioException {
        return id == null ? new String[campos] : dao.editar(modulo, id);
    }

    private JComboBox<Opcion> catalogo(Catalogo tipo, String actual) throws SQLException {
        JComboBox<Opcion> combo = new JComboBox<>();
        for (Opcion opcion : dao.opciones(tipo, actual)) {
            combo.addItem(opcion);
            if (opcion.id.equals(actual)) {
                combo.setSelectedItem(opcion);
            }
        }
        if (actual == null) {
            combo.setSelectedIndex(-1);
        }
        return combo;
    }

    private static String codigo(JComboBox<Opcion> combo) {
        Opcion opcion = (Opcion) combo.getSelectedItem();
        return opcion == null ? null : opcion.id;
    }

    private static JComboBox<String> lista(String valor, String... opciones) {
        JComboBox<String> combo = new JComboBox<>(opciones);
        if (valor != null) {
            combo.setSelectedItem(valor);
        }
        return combo;
    }

    private static JSpinner fecha(String valor) {
        return Estilo.selectorFecha(valor == null ? LocalDate.now() : LocalDate.parse(valor));
    }

    private static JTextField campo(String valor) {
        return new JTextField(valor, 22);
    }

    private static String texto(JTextField campo) {
        return campo.getText().trim();
    }

    private static JPanel formulario(String[] nombres, JComponent... campos) {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.LINE_START;
        c.insets = new Insets(4, 4, 4, 10);
        for (int i = 0; i < campos.length; i++) {
            c.gridy = i;
            c.gridx = 0;
            c.weightx = 0;
            c.fill = GridBagConstraints.NONE;
            JLabel nombre = new JLabel(nombres[i]);
            nombre.setLabelFor(campos[i]);
            panel.add(nombre, c);
            c.gridx = 1;
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            panel.add(campos[i], c);
        }
        return panel;
    }

    @FunctionalInterface
    private interface Accion {
        void ejecutar() throws SQLException, NegocioException, ParseException;
    }
}
