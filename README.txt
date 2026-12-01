SISTEMA DE CONTROL DE ASISTENCIA - OMODA Y JAECOO (NetBeans + SQLite)

REQUISITOS: NetBeans 8.2 (o más nuevo) y JDK 8. El código está escrito para Java 8.

CÓMO ABRIRLO EN NETBEANS
1. Archivo > Abrir proyecto > elige la carpeta AsistenciaOmoda (la que tiene el pom.xml).
2. Espera a que NetBeans descargue las librerías (necesita internet la primera vez):
   sqlite-jdbc (base de datos), OpenPDF (PDF) y FlatLaf (diseño).
3. Clic derecho en el proyecto > Run (o F6).

COMPILAR Y EJECUTAR
1. Con JDK 8 actualizado y Maven, ejecuta mvn clean package en la carpeta del pom.xml.
2. Ejecuta: java -jar target/AsistenciaOmoda-1.0-ejecutable.jar
   También puedes abrir el JAR con doble clic si el sistema tiene la extensión .jar asociada a Java.
3. Si distribuyes el JAR fuera de target/, conserva data/asistenciaomoda.db junto al JAR,
   dentro de la subcarpeta data/.
4. Para usar otra base compatible:
   java -Domoda.db="ruta/asistenciaomoda.db" -jar target/AsistenciaOmoda-1.0-ejecutable.jar

USUARIOS DE PRUEBA
   ADMIN     / ADMIN2026      (administrador)
   SEGDIA    / SEGDIA2026     (agente de seguridad)
   SEGNOCHE  / SEGNOCHE2026   (agente de seguridad)

DATOS
   La base está en data/asistenciaomoda.db (tiene datos del 18 al 25 de noviembre de 2026).
   En los reportes elige DESDE 18/11/2026 y HASTA 25/11/2026 para verlos.
   bd/asistenciaomoda.sql permite crear una base de prueba nueva.
   Importa el script en un archivo nuevo, por ejemplo:
       sqlite3 data/asistenciaomoda_prueba.db < bd/asistenciaomoda.sql

FUNCIONES
   El administrador puede dar de alta, editar, activar o desactivar personal.
   También puede crear, modificar o anular ausencias y gestionar la programación.
   En Usuarios y roles puede crear cuentas, cambiar sus claves y roles, y cambiar
   su estado. Los agentes de seguridad conservan las pantallas de consulta y
   pueden usar el registro simulado.
   El administrador puede registrar ingresos y salidas manuales con fecha, hora y motivo.
   Facial y Huella guardan marcas de simulación después de seleccionar a una persona
   y confirmar el tipo de marca. La vista previa usa íconos y no accede a dispositivos.
   Los reportes permiten consultar por fecha o periodo y exportar a PDF.

BASES EXISTENTES
   La aplicación añade la columna de estado de usuario cuando abre una base antigua.
   Las cuentas existentes siguen activas. Al validar por primera vez una clave antigua,
   se sustituye por PBKDF2 con HMAC-SHA-256, sal aleatoria por usuario y 600 000 iteraciones.
   Las claves nuevas y las cuentas de demostración incluidas ya usan este formato.
   Las cuentas inactivas no pueden iniciar sesión.

CARPETAS
   src/main/java/pe/omoda/asistencia  -> el código
   data                               -> la base SQLite (NetBeans debe ejecutar desde la carpeta del proyecto)
   bd                                 -> el script SQL

EQUIVALENCIAS CON LA VERSIÓN DE C#
   CONEXION.cs        -> Conexion.java
   SESION.cs          -> Sesion.java
   ESTILO.cs          -> Estilo.java
   GeneradorPDF.cs    -> GeneradorPDF.java (OpenPDF en lugar de iTextSharp)
   Procedimientos SQL -> AsistenciaDAO.java (SQLite no tiene procedimientos almacenados)
   frmLogin, frmMenu, frmReporteDia, frmReporteSemanal, frmRegistroAsistencia, frmPersonal,
   frmAusencias, frmProgramacion -> FrmLogin, FrmMenu, PnlReporteDia, PnlReporteSemanal, PnlRegistro, PnlTabla
